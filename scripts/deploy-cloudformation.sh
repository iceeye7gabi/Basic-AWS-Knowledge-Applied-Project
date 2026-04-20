#!/usr/bin/env bash
# Deploy the single application CloudFormation stack (no Terraform apply).
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
REGION="${AWS_REGION:-eu-central-1}"
STACK_NAME="${CFN_STACK_NAME:-cloud-foundations-demo-app}"
NAME_PREFIX="${NAME_PREFIX:-cloudfdemo}"
TEMPLATE="$ROOT/infra/cloudformation/template.yaml"

if [[ ! -f "$TEMPLATE" ]]; then
  echo "Template not found: $TEMPLATE" >&2
  exit 1
fi

if [[ -z "${DB_PASSWORD:-}" ]]; then
  echo "Set DB_PASSWORD (min 10 chars), e.g. export DB_PASSWORD=\$(openssl rand -hex 16)" >&2
  exit 1
fi

export AWS_DEFAULT_REGION="$REGION"

echo "==> Deploying stack '$STACK_NAME' in $REGION ..."

aws cloudformation deploy \
  --region "$REGION" \
  --stack-name "$STACK_NAME" \
  --template-file "$TEMPLATE" \
  --capabilities CAPABILITY_NAMED_IAM \
  --tags "Application=cloud-foundations-demo" "Environment=dev" \
  --parameter-overrides \
    "NamePrefix=$NAME_PREFIX" \
    "DbPassword=$DB_PASSWORD" \
    "ContainerImage=" \
    "ContainerPort=8080" \
    "HealthCheckPath=/actuator/health"

echo "==> Outputs:"
aws cloudformation describe-stacks --region "$REGION" --stack-name "$STACK_NAME" --query 'Stacks[0].Outputs' --output table

echo "==> Reminder: tasks use ECR :latest (see EcrRepositoryUri). Authenticate, docker build, tag, and push before expecting the ALB to serve the app."
