#!/usr/bin/env bash
# Prefer Terraform destroy when state exists; otherwise best-effort AWS cleanup by name.
# Then deploys the CloudFormation application stack.
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
REGION="${AWS_REGION:-eu-central-1}"
STACK_NAME="${CFN_STACK_NAME:-cloud-foundations-demo-app}"
NAME_PREFIX="${NAME_PREFIX:-cloudfdemo}"
TEMPLATE="$ROOT/infra/cloudformation/template.yaml"
TF_DIR="$ROOT/infra/terraform"

if [[ ! -f "$TEMPLATE" ]]; then
  echo "Template not found: $TEMPLATE" >&2
  exit 1
fi

if [[ -z "${DB_PASSWORD:-}" ]]; then
  echo "Set DB_PASSWORD (min 10 chars) for the new RDS user in CloudFormation." >&2
  exit 1
fi

export AWS_REGION

if [[ -f "$TF_DIR/terraform.tfstate" || -f "$TF_DIR/terraform.tfstate.backup" ]]; then
  echo "==> Found Terraform state under $TF_DIR — running terraform destroy"
  export AWS_DEFAULT_REGION="$REGION"
  (cd "$TF_DIR" && terraform init -input=false && terraform destroy -auto-approve -input=false)
else
  echo "==> No Terraform state in $TF_DIR — running legacy name-based cleanup."
  bash "$ROOT/scripts/_legacy-aws-cleanup-by-name.sh" "$REGION" || true
fi

echo "==> Deploying CloudFormation stack: $STACK_NAME"

aws cloudformation deploy \
  --region "$REGION" \
  --stack-name "$STACK_NAME" \
  --template-file "$TEMPLATE" \
  --capabilities CAPABILITY_NAMED_IAM \
  --tags "Application=cloud-foundations-demo" "Environment=dev" \
  --parameter-overrides \
    "NamePrefix=$NAME_PREFIX" \
    "DbPassword=$DB_PASSWORD" \
    "ContainerImage=public.ecr.aws/docker/library/nginx:alpine" \
    "ContainerPort=80" \
    "HealthCheckPath=/"

echo "==> Stack outputs:"
aws cloudformation describe-stacks --region "$REGION" --stack-name "$STACK_NAME" --query 'Stacks[0].Outputs' --output table
