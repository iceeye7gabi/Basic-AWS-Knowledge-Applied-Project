#!/usr/bin/env bash
#
# Tear down AWS resources for this demo project (Terraform-era and/or CloudFormation
# with NamePrefix cloudfdemo). Safe to re-run; skips missing resources.
#
# Why it looked "stuck" before: RDS deletion is slow and `aws rds wait` prints nothing
# for many minutes. This version polls and logs progress.
#
set -uo pipefail

REGION="${1:-eu-central-1}"
export AWS_DEFAULT_REGION="$REGION"

log() { echo "[$(date -u +%H:%M:%S)] $*"; }

wait_rds_gone() {
  local id="$1"
  local max_minutes="${2:-45}"
  local interval=30
  local max_iters=$((max_minutes * 60 / interval))
  local i=0
  log "Waiting for RDS instance '$id' to disappear (can take 10–25+ minutes; checking every ${interval}s, max ~${max_minutes}m)..."
  while (( i < max_iters )); do
    if ! aws rds describe-db-instances --region "$REGION" --db-instance-identifier "$id" &>/dev/null; then
      log "RDS '$id' is gone after ~$((i * interval))s."
      return 0
    fi
    status=$(aws rds describe-db-instances --region "$REGION" --db-instance-identifier "$id" --query 'DBInstances[0].DBInstanceStatus' --output text 2>/dev/null || echo "?")
    log "  ... RDS '$id' status=$status (check $((i + 1))/${max_iters}, ~$((i * interval))s elapsed)"
    sleep "$interval"
    i=$((i + 1))
  done
  log "WARN: RDS '$id' still present after ~${max_minutes}m — check RDS console or increase wait."
  return 1
}

delete_cfn_stack() {
  local stack="$1"
  if ! aws cloudformation describe-stacks --region "$REGION" --stack-name "$stack" &>/dev/null; then
    return 0
  fi
  log "CloudFormation: deleting stack '$stack' (can take many minutes)..."
  aws cloudformation delete-stack --region "$REGION" --stack-name "$stack"
  local i=0
  local interval=30
  while (( i < 120 )); do
    if ! aws cloudformation describe-stacks --region "$REGION" --stack-name "$stack" &>/dev/null; then
      log "Stack '$stack' fully removed."
      return 0
    fi
    st=$(aws cloudformation describe-stacks --region "$REGION" --stack-name "$stack" --query 'Stacks[0].StackStatus' --output text 2>/dev/null || echo "?")
    log "  ... stack $stack status=$st ($((i * interval))s)"
    sleep "$interval"
    i=$((i + 1))
  done
  log "WARN: stack '$stack' still in progress after 60m — check CloudFormation console."
}

cleanup_ecs() {
  local cluster="$1"
  local service="${cluster}-svc"
  if ! aws ecs describe-clusters --region "$REGION" --clusters "$cluster" --query 'clusters[0].status' --output text 2>/dev/null | grep -q ACTIVE; then
    return 0
  fi
  log "ECS: draining and deleting service '$service' on cluster '$cluster'"
  aws ecs update-service --region "$REGION" --cluster "$cluster" --service "$service" --desired-count 0 &>/dev/null || true
  aws ecs delete-service --region "$REGION" --cluster "$cluster" --service "$service" --force &>/dev/null || true
  log "ECS: waiting for service '$service' to finish delete..."
  local j=0
  while (( j < 60 )); do
    n=$(aws ecs describe-services --region "$REGION" --cluster "$cluster" --services "$service" --query 'length(services)' --output text 2>/dev/null || echo 0)
    if [[ "${n:-0}" == "0" ]]; then
      break
    fi
    st=$(aws ecs describe-services --region "$REGION" --cluster "$cluster" --services "$service" --query 'services[0].status' --output text 2>/dev/null || echo "?")
    log "  ... service status=$st ($j)"
    sleep 5
    j=$((j + 1))
  done
  aws ecs delete-cluster --region "$REGION" --cluster "$cluster" &>/dev/null || true
  log "ECS: cluster '$cluster' delete requested."
}

cleanup_alb_for_prefix() {
  local prefix="$1"
  for lb_arn in $(aws elbv2 describe-load-balancers --region "$REGION" --query "LoadBalancers[?starts_with(LoadBalancerName, '${prefix}')].LoadBalancerArn" --output text 2>/dev/null); do
    [[ -z "$lb_arn" || "$lb_arn" == "None" ]] && continue
    log "ELB: deleting listeners on $lb_arn"
    for ls_arn in $(aws elbv2 describe-listeners --region "$REGION" --load-balancer-arn "$lb_arn" --query 'Listeners[].ListenerArn' --output text 2>/dev/null); do
      [[ -z "$ls_arn" ]] && continue
      aws elbv2 delete-listener --region "$REGION" --listener-arn "$ls_arn" &>/dev/null || true
    done
    aws elbv2 delete-load-balancer --region "$REGION" --load-balancer-arn "$lb_arn" &>/dev/null || true
  done
  local k=0
  while (( k < 40 )); do
    cnt=$(aws elbv2 describe-load-balancers --region "$REGION" --query "length(LoadBalancers[?starts_with(LoadBalancerName, '${prefix}')])" --output text 2>/dev/null || echo 99)
    [[ "${cnt:-99}" == "0" ]] && break
    log "  ... waiting for ALB with prefix '${prefix}' to disappear ($k)"
    sleep 5
    k=$((k + 1))
  done
  for tg_arn in $(aws elbv2 describe-target-groups --region "$REGION" --query "TargetGroups[?starts_with(TargetGroupName, '${prefix}')].TargetGroupArn" --output text 2>/dev/null); do
    [[ -z "$tg_arn" || "$tg_arn" == "None" ]] && continue
    aws elbv2 delete-target-group --region "$REGION" --target-group-arn "$tg_arn" &>/dev/null || true
  done
}

log "=== Teardown in region $REGION (project: Cloud Foundations Demo) ==="
log "Nothing prints for a long time only if RDS or CloudFormation is still deleting — that is normal."

# Known CloudFormation stack names from README / scripts
for stack in cloud-foundations-demo-app cloudfdemo-stack; do
  delete_cfn_stack "$stack" || true
done

for prefix in cloud-foundations-demo cloudfdemo; do
  log "--- Prefix: $prefix ---"
  cleanup_ecs "$prefix"
  cleanup_alb_for_prefix "$prefix"

  rds_id="${prefix}-pg"
  if aws rds describe-db-instances --region "$REGION" --db-instance-identifier "$rds_id" &>/dev/null; then
    log "RDS: delete $rds_id"
    aws rds delete-db-instance --region "$REGION" --db-instance-identifier "$rds_id" --skip-final-snapshot --delete-automated-backups &>/dev/null || true
    wait_rds_gone "$rds_id" 50 || true
  fi

  aws rds delete-db-subnet-group --region "$REGION" --db-subnet-group-name "${prefix}-db-subnets" &>/dev/null || true

  if aws ecr describe-repositories --region "$REGION" --repository-names "$prefix" &>/dev/null; then
    log "ECR: delete repository $prefix"
    aws ecr delete-repository --region "$REGION" --repository-name "$prefix" --force &>/dev/null || true
  fi

  aws logs delete-log-group --region "$REGION" --log-group-name "/ecs/${prefix}" &>/dev/null || true

  for role in "${prefix}-ecs-exec" "${prefix}-ecs-task"; do
    if aws iam get-role --role-name "$role" &>/dev/null; then
      log "IAM: delete role $role"
      for arn in $(aws iam list-attached-role-policies --role-name "$role" --query 'AttachedPolicies[].PolicyArn' --output text 2>/dev/null); do
        [[ -z "$arn" ]] && continue
        aws iam detach-role-policy --role-name "$role" --policy-arn "$arn" &>/dev/null || true
      done
      for policy in $(aws iam list-role-policies --role-name "$role" --query 'PolicyNames[]' --output text 2>/dev/null); do
        [[ -z "$policy" ]] && continue
        aws iam delete-role-policy --role-name "$role" --policy-name "$policy" &>/dev/null || true
      done
      aws iam delete-role --role-name "$role" &>/dev/null || true
    fi
  done

  vpc_name="${prefix}-vpc"
  VPC_ID=$(aws ec2 describe-vpcs --region "$REGION" --filters "Name=tag:Name,Values=$vpc_name" --query 'Vpcs[0].VpcId' --output text 2>/dev/null || true)
  if [[ -n "${VPC_ID:-}" && "$VPC_ID" != "None" ]]; then
    log "VPC: delete $VPC_ID ($vpc_name)"
    for eni in $(aws ec2 describe-network-interfaces --region "$REGION" --filters "Name=vpc-id,Values=$VPC_ID" --query 'NetworkInterfaces[].NetworkInterfaceId' --output text 2>/dev/null); do
      [[ -z "$eni" ]] && continue
      aws ec2 delete-network-interface --region "$REGION" --network-interface-id "$eni" &>/dev/null || true
    done
    for igw in $(aws ec2 describe-internet-gateways --region "$REGION" --filters "Name=attachment.vpc-id,Values=$VPC_ID" --query 'InternetGateways[].InternetGatewayId' --output text); do
      [[ -z "$igw" ]] && continue
      aws ec2 detach-internet-gateway --region "$REGION" --internet-gateway-id "$igw" --vpc-id "$VPC_ID" &>/dev/null || true
      aws ec2 delete-internet-gateway --region "$REGION" --internet-gateway-id "$igw" &>/dev/null || true
    done
    for rtb in $(aws ec2 describe-route-tables --region "$REGION" --filters "Name=vpc-id,Values=$VPC_ID" --query 'RouteTables[].RouteTableId' --output text); do
      [[ -z "$rtb" ]] && continue
      is_main=$(aws ec2 describe-route-tables --region "$REGION" --route-table-ids "$rtb" --query 'length(RouteTables[0].Associations[?Main==`true`])' --output text 2>/dev/null || echo 0)
      if [[ "${is_main:-0}" != "0" ]]; then
        continue
      fi
      for assoc in $(aws ec2 describe-route-tables --region "$REGION" --route-table-ids "$rtb" --query 'RouteTables[0].Associations[].RouteTableAssociationId' --output text 2>/dev/null); do
        [[ -z "$assoc" ]] && continue
        aws ec2 disassociate-route-table --region "$REGION" --association-id "$assoc" &>/dev/null || true
      done
      aws ec2 delete-route-table --region "$REGION" --route-table-id "$rtb" &>/dev/null || true
    done
    for _ in $(seq 1 8); do
      for sg in $(aws ec2 describe-security-groups --region "$REGION" --filters "Name=vpc-id,Values=$VPC_ID" --query 'SecurityGroups[?GroupName!=`default`].GroupId' --output text); do
        [[ -z "$sg" ]] && continue
        aws ec2 delete-security-group --region "$REGION" --group-id "$sg" &>/dev/null || true
      done
      sleep 3
    done
    for sub in $(aws ec2 describe-subnets --region "$REGION" --filters "Name=vpc-id,Values=$VPC_ID" --query 'Subnets[].SubnetId' --output text); do
      [[ -z "$sub" ]] && continue
      aws ec2 delete-subnet --region "$REGION" --subnet-id "$sub" &>/dev/null || true
    done
    aws ec2 delete-vpc --region "$REGION" --vpc-id "$VPC_ID" &>/dev/null || true
  fi
done

log "=== Teardown pass finished ==="
