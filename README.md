# Cloud Foundations Demo

Small **Java 21 + Spring Boot** web app that teaches **AWS Certified Cloud Practitioner** ideas by example: you run real code, see a dashboard, hit health endpoints, and read how each part maps to AWS services and practices.

## Project overview

- **Domain**: “deployment environments” (dev / test / prod style tiers) with health signals, component counts, and deployment labels.
- **UI**: Thymeleaf pages (dashboard, CRUD, status, concepts tour).
- **Data**: PostgreSQL via Spring Data JPA (H2 in tests only).
- **Ops**: Spring Boot Actuator (`/actuator/health`, `/actuator/info`), Docker + Compose, GitHub Actions CI.
- **IaC**: **CloudFormation** defines the application as **one stack**. **Terraform** restores the same topology in code so you can run **`terraform destroy`** when you have state, then deploy the stack with CloudFormation.

```text
cloud-foundations-demo/
├── pom.xml
├── Dockerfile
├── docker-compose.yml
├── .github/workflows/
│   ├── ci.yml
│   ├── deploy-aws-manual.yml   # manual-only deploy to AWS (CloudFormation)
│   └── push-ecr-manual.yml     # manual build + push Docker image to ECR
├── infra/
│   ├── cloudformation/
│   │   ├── template.yaml       # single stack = application in AWS Console
│   │   └── .cfnlintrc
│   └── terraform/
│       ├── *.tf
│       ├── terraform.tfvars.example
│       └── .terraform.lock.hcl # commit for reproducible providers
├── scripts/
│   ├── deploy-cloudformation.sh         # CFN-only deploy (default region eu-central-1)
│   ├── destroy-legacy-and-deploy.sh   # terraform destroy OR legacy cleanup, then CFN deploy
│   └── _legacy-aws-cleanup-by-name.sh # teardown by name when no terraform.tfstate
└── src/
    ├── main/java/com/cloudfoundations/demo/
    │   ├── CloudFoundationsDemoApplication.java
    │   ├── config/          # sample seed data
    │   ├── controller/      # web layer
    │   ├── dto/             # form models
    │   ├── exception/       # basic error handling
    │   ├── model/           # JPA entities + enums
    │   ├── repository/      # Spring Data JPA
    │   └── service/         # business logic
    ├── main/resources/
    │   ├── application.yml
    │   ├── application-test.yml
    │   ├── static/css/
    │   └── templates/
    └── test/java/...        # unit + Spring Boot tests
```

## How to run locally

**Prerequisites**: Java 21, Maven 3.9+, PostgreSQL 16 listening on `localhost:5432`.

1. Create database and role (example):

   ```bash
   createdb cloudfoundations
   createuser demo -P
   ```

   Grant access as appropriate for your setup.

2. Export connection settings (or rely on defaults matching `application.yml`):

   ```bash
   export DATABASE_URL=jdbc:postgresql://localhost:5432/cloudfoundations
   export DATABASE_USERNAME=demo
   export DATABASE_PASSWORD=your_password
   ```

3. Run the app:

   ```bash
   mvn spring-boot:run
   ```

4. Open **http://localhost:8080** (dashboard), **http://localhost:8080/environments**, **http://localhost:8080/status**, **http://localhost:8080/concepts**, and **http://localhost:8080/actuator/health**.

> **Security note (foundational)**: demo defaults are for learning, not production. In AWS you would store secrets in **Secrets Manager** or **Parameter Store**, restrict **IAM** access, and never commit real passwords.

## How to run with Docker Compose

From the project root:

```bash
docker compose up --build
```

Then browse to **http://localhost:8080**. PostgreSQL is the `db` service; the app waits for the database health check before starting.

To stop:

```bash
docker compose down
```

## Infrastructure as code (AWS)

**CloudFormation** is the mechanism you use to **create** the application: one template, one stack, one place in the console.

**Terraform** lives in `infra/terraform/` as a **parallel description** of the same topology (default AWS region **`eu-central-1`**) so you can:

- run **`terraform destroy`** when you still have **`terraform.tfstate`** (clean, ordered teardown in that region); then
- deploy (or re-deploy) with **`aws cloudformation deploy`** in the same region, as below.

Do **not** apply both to the same environment at the same time (name collisions on ECR, IAM roles, and so on). Typical flow: **destroy Terraform → deploy CloudFormation**.

If you **do not** have Terraform state anymore, use **`scripts/_legacy-aws-cleanup-by-name.sh`** (invoked automatically from **`destroy-legacy-and-deploy.sh`**) or clean up manually before deploying CloudFormation.

### Terraform (destroy / optional apply)

```bash
cd infra/terraform
cp terraform.tfvars.example terraform.tfvars   # optional
terraform init
terraform plan
# Tear down everything tracked in state:
terraform destroy
```

Use the **same `aws_region` and `project_name`** values you used when the resources were created, otherwise state will not match.

#### If `terraform destroy` says “state lock” or “terraform.tfstate: no such file”

1. **Use this project’s module directory** (your prompt should show the full path ending in **`Basic-AWS-Knowledge-Applied-Project/infra/terraform`**, not a different folder named `terraform`):

   ```bash
   cd /path/to/Basic-AWS-Knowledge-Applied-Project/infra/terraform
   ```

2. **Clear a stale local lock** (safe when you are the only person using this state):

   ```bash
   rm -f .terraform.tfstate.lock.info terraform.tfstate.lock.info
   terraform init -input=false
   terraform destroy
   ```

3. **No `terraform.tfstate` on this machine** — Terraform has nothing to tear down. It never created or never copied state here, so **`terraform destroy` cannot delete AWS resources**. Use the name-based cleanup instead, then CloudFormation:

   ```bash
   export AWS_REGION=eu-central-1   # same region as the resources you are cleaning
   ./scripts/_legacy-aws-cleanup-by-name.sh "$AWS_REGION"
   ```

   The script **logs a timestamp every 30 seconds** while RDS or CloudFormation finishes; long silences usually mean RDS is still deleting (often **10–25 minutes**), not a hang.

   Or run **`./scripts/destroy-legacy-and-deploy.sh`** (it picks Terraform destroy only when `terraform.tfstate` or `terraform.tfstate.backup` exists).

### One-shot: destroy (Terraform if possible) then CloudFormation

From the repo root (defaults to **`eu-central-1`**; override with `AWS_REGION` if needed):

```bash
chmod +x scripts/destroy-legacy-and-deploy.sh scripts/_legacy-aws-cleanup-by-name.sh scripts/deploy-cloudformation.sh
export AWS_REGION=eu-central-1
export DB_PASSWORD="$(openssl rand -hex 16)"
./scripts/destroy-legacy-and-deploy.sh
```

If **`infra/terraform/terraform.tfstate`** exists, the script runs **`terraform destroy`**. Otherwise it runs the legacy name-based cleanup, then **`aws cloudformation deploy`** with **`NamePrefix=cloudfdemo`** (short prefix required by the CloudFormation template). **Save `DB_PASSWORD`**.

**What the CloudFormation stack creates:**

- VPC with **two public subnets** (ALB + ECS Fargate tasks with public IPs for image pulls) and **two private subnets** (RDS only; **no NAT gateway** to keep monthly cost lower for learning).
- **Application Load Balancer** on port 80 forwarding to the service.
- **Amazon ECS** on **Fargate** (single task by default).
- **Amazon RDS for PostgreSQL** (`cloudfoundations` database, user `demo`).
- **Amazon ECR** repository for your container image.
- **CloudWatch Logs** group for ECS task logs.
- **IAM** roles for the ECS task execution path.

**Cost warning**: RDS, ALB, and Fargate accrue charges. Delete the stack when you are done experimenting:

```bash
aws cloudformation delete-stack --region eu-central-1 --stack-name YOUR_STACK_NAME
```

### Deploy the application stack

Primary region for this repo is **`eu-central-1`** (Frankfurt), aligned with the Terraform default in `infra/terraform/variables.tf` so **`terraform destroy`** targets the same region once you have state.

**Option A — helper script** (from repo root):

```bash
chmod +x scripts/deploy-cloudformation.sh
export AWS_REGION=eu-central-1
export DB_PASSWORD="$(openssl rand -hex 16)"
./scripts/deploy-cloudformation.sh
```

**Option B — AWS CLI** (set `--region` explicitly):

```bash
aws cloudformation deploy \
  --region eu-central-1 \
  --stack-name cloud-foundations-demo-app \
  --template-file infra/cloudformation/template.yaml \
  --capabilities CAPABILITY_NAMED_IAM \
  --tags Application=cloud-foundations-demo Environment=dev \
  --parameter-overrides \
    NamePrefix=cloudfdemo \
    DbPassword='REPLACE_WITH_LONG_RANDOM_PASSWORD' \
    ContainerImage= \
    ContainerPort=8080 \
    HealthCheckPath=/actuator/health
```

Use a **strong** `DbPassword` (never commit it). `NamePrefix` must stay short so generated ALB and target group names stay within AWS limits.

**Container image:** leave **`ContainerImage` empty** (as above) to use **`{account}.dkr.ecr.{region}.amazonaws.com/{NamePrefix}:latest`** from this stack’s ECR. Build and push your Spring Boot image to that repository **before** or **right after** the first deploy; ECS tasks stay unhealthy until an image exists. To smoke-test infra only, set **`ContainerImage`** to a public placeholder (for example **`public.ecr.aws/docker/library/nginx:alpine`**) and use **`ContainerPort=80`** with **`HealthCheckPath=/`**.

After the stack is `CREATE_COMPLETE`, open **CloudFormation → Stacks → your stack → Outputs** for the load balancer URL, ECR URI, and RDS endpoint.

The template passes the database password into the ECS task as a plain environment variable (acceptable for a lab; production would use **Secrets Manager** and tighter IAM).

### CI gates

The **`iac`** job runs **Terraform** `fmt` / `init -backend=false` / `validate` and **`cfn-lint`** on the CloudFormation template so both paths stay syntactically sound without calling `apply` or `deploy`.

### Deploy from GitHub (manual only)

Workflow: **`.github/workflows/deploy-aws-manual.yml`**

- **Trigger**: only **`workflow_dispatch`** (Actions → **Deploy to AWS (CloudFormation)** → **Run workflow**). It does **not** run on push or pull request.
- **What it does**: runs **`aws cloudformation deploy`** with `infra/cloudformation/template.yaml`, same parameters as the local deploy script (empty **`ContainerImage`** → stack ECR **`:latest`**, port **8080**, health **`/actuator/health`**).

**Repository secrets** (Settings → Secrets and variables → Actions):

| Secret | Purpose |
| --- | --- |
| `AWS_ACCESS_KEY_ID` | IAM user or access key with permission to create/update the stack and resources (lab accounts often use a scoped policy; never use the root user). |
| `AWS_SECRET_ACCESS_KEY` | Matching secret key. |
| `CFN_DB_PASSWORD` | RDS master password for user `demo` (**minimum 10 characters**). Same value is passed into the ECS task environment by the template. |

Optional workflow inputs when you click **Run workflow**: **aws_region** (default `eu-central-1`), **stack_name**, **name_prefix**.

For production-style setups, prefer **OIDC** (`aws-actions/configure-aws-credentials` with a role and `id-token: write`) instead of long-lived access keys; this repo uses keys to stay Cloud Practitioner–simple.

### Push container image to ECR (manual)

Workflow: **`.github/workflows/push-ecr-manual.yml`**

- **Trigger**: **Actions** → **Push image to ECR** → **Run workflow**.
- **What it does**: builds the repo **`Dockerfile`** and pushes **`{account}.dkr.ecr.{region}.amazonaws.com/{ecr_repository_name}:{image_tag}`** (defaults match the deploy script: region **`eu-central-1`**, repo name **`cloudfdemo`**, tag **`latest`**).
- **Secrets**: only **`AWS_ACCESS_KEY_ID`** and **`AWS_SECRET_ACCESS_KEY`** (same as deploy). The IAM principal needs **ECR push** permissions on that repository (for example **`AmazonEC2ContainerRegistryPowerUser`** for a lab).
- **When to run it**: after the CloudFormation stack has created the **ECR** repository, and **before** (or right after) ECS tasks are expected to pull **`…:latest`** so you avoid **`CannotPullContainerError`**.

## How CI/CD works

Workflow: `.github/workflows/ci.yml`

1. **`iac` job**: Terraform `fmt` / `init -backend=false` / `validate`, plus **`cfn-lint`** on `infra/cloudformation/template.yaml`.
2. **`build-test-package` job**: **Checkout** the repository.
3. **Set up Temurin JDK 21** with **Maven dependency caching** (`cache: maven` on `actions/setup-java`).
4. **`mvn verify`**: compile, run tests, build the JAR.
5. **Build a Docker image** with `docker/build-push-action` (`load: true`, no registry push) so the Dockerfile stays honest in CI.
6. **`docker compose config >/dev/null`**: validates `docker-compose.yml` syntax (infrastructure-as-code style gate).

**Separate workflows** (Actions tab only): **`.github/workflows/deploy-aws-manual.yml`** (CloudFormation deploy) and **`.github/workflows/push-ecr-manual.yml`** (build and push the app image to ECR); see above.

This mirrors the idea of **CodeBuild** (build + test) plus a container build step; orchestration here is **GitHub Actions** instead of **CodePipeline**, but the *principles* (automated gates, repeatable artifact) are the same.

## AWS Cloud Practitioner concepts demonstrated

| Concept | How this repo illustrates it |
| --- | --- |
| **Scalability** | App tier is stateless; session data is not stored in the JVM. Adding more instances is the horizontal scale pattern (would sit behind a load balancer in AWS). |
| **Elasticity** | Not auto-scaled here, but the **dashboard aggregates health** the way policies might use metrics to scale in/out. |
| **High availability** | Compose runs app + DB; in AWS you would use **multiple AZs**, health checks, and redundant capacity. **Actuator health** models probe-based routing. |
| **Fault tolerance** | DB runs separately from the app process; failure domains are separated (like **RDS** separate from **EC2/ECS** tasks). |
| **Security basics** | Credentials via **environment variables**; validation on input; README calls out least privilege and secret handling. |
| **Managed services mindset** | PostgreSQL models “durable data as a service” (compare **Amazon RDS** vs self-managed DB on **EC2**). |
| **Monitoring / observability** | `/actuator/health`, `/actuator/info`, and Spring logs are stand-ins for **CloudWatch** metrics, alarms, and structured logging. |
| **Infrastructure automation** | `Dockerfile`, `docker-compose.yml`, CI workflow, **CloudFormation** stack template, and **Terraform** mirror for destroy/teaching parity. |
| **CI/CD basics** | Automated build, test, image build, and compose validation on each push/PR. |

### Shared responsibility model (short)

- **AWS responsibility**: physical infrastructure, virtualization, and security *of* the cloud for managed services (varies by service).
- **Customer responsibility**: data classification, IAM policies, patching strategy for what you control (for example container images), and secure application code.

### Pricing mindset (short)

- **Pay-as-you-go**: you pay for what runs (hours of compute, GB-months of storage, requests).
- **Managed vs self-managed**: RDS costs more operational convenience than raw EC2 with DIY PostgreSQL, but you trade money for reduced undifferentiated heavy lifting.

## How this would map to real AWS services

High-level “AWS-style” view of the same logical architecture (educational diagram):

```mermaid
flowchart LR
  subgraph Users["Users"]
    U[Browser]
  end

  subgraph Edge["Edge networking"]
    R53[Route 53]
    CF[CloudFront optional]
  end

  subgraph Compute["Compute"]
    ALB[Elastic Load Balancing]
    ASG[Auto Scaling]
    EC2[EC2 instances]
    ECS[ECS/Fargate tasks]
  end

  subgraph Data["Data plane"]
    RDS[(Amazon RDS PostgreSQL)]
    S3[S3 static assets optional]
  end

  subgraph Sec["Security & governance"]
    IAM[IAM roles policies]
    SM[Secrets Manager / SSM]
  end

  subgraph Ops["Operations"]
    CW[CloudWatch metrics logs alarms]
    CWD[CloudWatch dashboards]
  end

  subgraph CICD["Delivery"]
    GH[GitHub Actions]
    CB[AWS CodeBuild comparable step]
    CP[AWS CodePipeline optional]
    ECR[Amazon ECR image registry]
  end

  U --> R53 --> ALB
  ALB --> ASG
  ASG --> EC2
  ALB --> ECS
  EC2 --> RDS
  ECS --> RDS
  EC2 --> CW
  ECS --> CW
  RDS --> CW
  IAM -. grants least privilege .-> EC2
  IAM -. grants least privilege .-> ECS
  SM -. database credentials .-> ECS
  GH --> CB
  CB --> ECR
  CP -. optional orchestration .-> CB

  classDef aws fill:#FF9900,stroke:#232F3E,color:#232F3E,font-weight:700;
  classDef awsDark fill:#232F3E,stroke:#FF9900,color:#F2F3F3,font-weight:700;
  classDef neutral fill:#FFFFFF,stroke:#AAB7B8,color:#232F3E;

  class R53,ALB,ASG,EC2,ECS,RDS,S3,IAM,SM,CW,CWD,CB,CP,ECR aws;
  class GH neutral;
```

**Narrative mapping**

| Piece of this demo | Typical AWS mapping |
| --- | --- |
| Spring Boot app | **EC2** (with ALB + ASG) or **ECS/Fargate** (preferred for container ops) |
| Dockerfile / container | Packaged image stored in **ECR**, deployed by **ECS** or **EKS** |
| PostgreSQL container | **Amazon RDS for PostgreSQL** (Multi-AZ for HA), or **Aurora** for higher managed scale |
| Static CSS | Could stay embedded, or move to **S3** + **CloudFront** for global edge caching |
| Health endpoints | **ELB/ALB target group health checks**, **ECS service health**, **Route 53** health checks (patterns vary) |
| Logs / metrics | **CloudWatch Logs**, **CloudWatch Metrics**, **CloudWatch Alarms**, **X-Ray** (tracing) when you need deeper insight |
| Secrets | **Secrets Manager** or **SSM Parameter Store** (never hard-code in Git) |
| DNS / entry | **Route 53** hosted zones and records pointing to ALB |
| CI/CD | This repo uses **GitHub Actions**; AWS-native equivalents include **CodePipeline + CodeBuild**, often publishing to **ECR** |

## Application architecture (logical)

```mermaid
flowchart TB
  subgraph Client["Client"]
    B[Web browser]
  end

  subgraph App["Spring Boot monolith"]
    C[Controllers Thymeleaf]
    S[Services]
    R[Spring Data JPA repositories]
  end

  subgraph Persistence["Persistence"]
    DB[(PostgreSQL)]
  end

  subgraph Probes["Observability"]
    A["Actuator /actuator/health"]
  end

  B -->|HTTP| C
  C --> S
  S --> R
  R --> DB
  B -->|HTTP| A
  A --> DB
```

## Design decisions (brief)

- **Monolith**: one deployable unit keeps the Cloud Practitioner story clear (no service mesh noise).
- **Thymeleaf**: fastest path to a visual dashboard without a separate SPA build.
- **DTO + validation**: shows “validate at boundaries,” similar to API Gateway request validation.
- **Actuator**: demonstrates operational endpoints separate from business HTML routes.
- **H2 only in tests**: keeps CI fast while production path stays PostgreSQL-shaped.
- **One CloudFormation stack** for create/update in AWS: resources roll up under one stack name in the console.
- **Terraform** alongside it: same layout in HCL so **`terraform destroy`** is available whenever state exists.

## License

Educational demo; use and modify freely for learning.
