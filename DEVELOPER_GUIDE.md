# Developer Guide - Product Management Application

This guide provides comprehensive information for developers working on the Product Management Application.

## Table of Contents

- [Project Overview](#project-overview)
- [Architecture](#architecture)
- [Technology Stack](#technology-stack)
- [Local Development Setup](#local-development-setup)
- [Development Workflow](#development-workflow)
- [Testing](#testing)
- [Debugging](#debugging)
- [Deployment](#deployment)
- [Troubleshooting](#troubleshooting)
- [Project Structure](#project-structure)

---

## Project Overview

The Product Management Application is a full-stack serverless application that allows users to enter and store product information. It demonstrates AWS integration patterns using:

- **Spring Boot** web application running on EC2
- **AWS Lambda** for serverless business logic
- **DynamoDB** for NoSQL data persistence
- **VPC networking** for security isolation

### Key Features

- Web form for product data entry
- Serverless processing via Lambda
- Persistent storage in DynamoDB
- Automated infrastructure deployment with Terraform
- Comprehensive unit test coverage

---

## Architecture

### Component Interaction Flow

```
User → Nginx (Port 80) → Spring Boot (Port 8080) → AWS Lambda → DynamoDB
                                                          ↓
                                                    CloudWatch Logs
```

### Network Architecture

- **VPC**: 10.0.0.0/16
- **Public Subnet**: 10.0.1.0/24 (EC2 instance)
- **Private Subnet**: 10.0.2.0/24 (Lambda function)
- **Internet Gateway**: For public subnet internet access
- **NAT Gateway**: For Lambda to access AWS services

### Security Model

- EC2 has IAM role with `lambda:InvokeFunction` permission
- Lambda has IAM role with DynamoDB write permissions
- Security groups restrict network access
- Lambda runs in VPC for network isolation

---

## Technology Stack

### Backend
- **Java 17** - Programming language
- **Spring Boot 3.2.0** - Web framework
- **Maven** - Build tool and dependency management

### Serverless
- **Python 3.11** - Lambda runtime
- **boto3** - AWS SDK for Python

### Infrastructure
- **Terraform** - Infrastructure as Code
- **AWS Services**: EC2, Lambda, DynamoDB, VPC, IAM

### Frontend
- **Thymeleaf** - Server-side templating
- **HTML/CSS** - UI components

### Testing
- **JUnit 5** - Java testing framework
- **Mockito** - Mocking framework for Java
- **Python unittest** - Python testing framework
- **pytest** - Alternative Python test runner

---

## Local Development Setup

### Prerequisites

Ensure you have the following installed:

```bash
# Required
- Java 17 or higher
- Maven 3.6+
- Python 3.11+
- pip
- AWS CLI v2
- Terraform 1.0+

# Optional but recommended
- Docker (for local testing)
- aws-sam-cli (for local Lambda testing)
- LocalStack (for local AWS services)
```

### Installation Steps

#### 1. Clone the Repository

```bash
git clone <repository-url>
cd terraform-aws-product-app
```

#### 2. Set Up Java Development Environment

```bash
# Verify Java version
java -version  # Should be 17+

# Verify Maven
mvn -version
```

#### 3. Set Up Python Environment

```bash
# Create virtual environment
python3 -m venv venv

# Activate virtual environment
source venv/bin/activate  # Linux/Mac
# or
.\venv\Scripts\activate  # Windows

# Install Lambda dependencies
pip install boto3

# Install test dependencies
cd lambda
pip install -r requirements-test.txt
cd ..
```

#### 4. Configure AWS Credentials

```bash
# Configure AWS CLI
aws configure

# Or set environment variables
export AWS_ACCESS_KEY_ID=your_access_key
export AWS_SECRET_ACCESS_KEY=your_secret_key
export AWS_DEFAULT_REGION=us-east-1
```

#### 5. Install Terraform

```bash
# Linux
wget https://releases.hashicorp.com/terraform/1.6.0/terraform_1.6.0_linux_amd64.zip
unzip terraform_1.6.0_linux_amd64.zip
sudo mv terraform /usr/local/bin/

# Verify
terraform version
```

---

## Development Workflow

### Running Spring Boot Application Locally

#### Option 1: Using Maven

```bash
cd spring-boot

# Set required environment variables
export LAMBDA_FUNCTION_NAME=your-lambda-function-name
export AWS_REGION=us-east-1

# Build the application
mvn clean package

# Run the application
mvn spring-boot:run

# Application will be available at http://localhost:8080
```

#### Option 2: Using JAR

```bash
cd spring-boot
mvn clean package
java -jar target/product-app-1.0.0.jar
```

#### Configuration

Edit `spring-boot/src/main/resources/application.properties` for local development:

```properties
server.port=8080
spring.application.name=product-app

# For local development, hardcode values or use environment variables
lambda.function.name=${LAMBDA_FUNCTION_NAME:local-lambda-function}
aws.region=${AWS_REGION:us-east-1}
```

### Testing Lambda Function Locally

#### Option 1: Using Python Directly

```bash
cd lambda

# Create a test event
cat > test_event.json <<EOF
{
  "productName": "Test Product",
  "productId": "PROD-001",
  "salesPrice": 99.99,
  "date": "2024-01-15",
  "salesperson": "John Doe"
}
EOF

# Set environment variable
export DYNAMODB_TABLE=your-table-name

# Test the function
python3 -c "
import index
import json

with open('test_event.json') as f:
    event = json.load(f)

result = index.lambda_handler(event, {})
print(json.dumps(result, indent=2))
"
```

#### Option 2: Using SAM CLI (Recommended)

First, create a `template.yaml` in the lambda directory:

```yaml
AWSTemplateFormatVersion: '2010-09-09'
Transform: AWS::Serverless-2016-10-31

Resources:
  ProductProcessor:
    Type: AWS::Serverless::Function
    Properties:
      CodeUri: .
      Handler: index.lambda_handler
      Runtime: python3.11
      Environment:
        Variables:
          DYNAMODB_TABLE: local-products-table
```

Then run:

```bash
cd lambda

# Invoke locally
sam local invoke ProductProcessor -e test_event.json

# Start local API
sam local start-api
```

#### Option 3: Using LocalStack

```bash
# Start LocalStack
docker run -d -p 4566:4566 localstack/localstack

# Create local DynamoDB table
aws --endpoint-url=http://localhost:4566 dynamodb create-table \
  --table-name products \
  --attribute-definitions AttributeName=productId,AttributeType=S AttributeName=date,AttributeType=S \
  --key-schema AttributeName=productId,KeyType=HASH AttributeName=date,KeyType=RANGE \
  --billing-mode PAY_PER_REQUEST

# Update Lambda code to use local endpoint for testing
```

### Making Code Changes

#### Spring Boot Changes

1. Modify Java files in `spring-boot/src/main/java/com/example/product/`
2. Rebuild: `mvn clean package`
3. Run tests: `mvn test`
4. Restart application

#### Lambda Changes

1. Modify `lambda/index.py`
2. Run tests: `python -m unittest test_index.py`
3. Test locally using one of the methods above
4. Package for deployment: Terraform will handle this automatically

#### Frontend Changes

1. Modify `spring-boot/src/main/resources/templates/product-form.html`
2. Refresh browser (Thymeleaf hot-reload if using Spring Boot DevTools)

### Hot Reload for Development

Add Spring Boot DevTools to `pom.xml`:

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-devtools</artifactId>
    <scope>runtime</scope>
    <optional>true</optional>
</dependency>
```

---

## Testing

### Running All Tests

```bash
# Python Lambda tests
cd lambda
python -m unittest test_index.py

# Or with pytest
pytest test_index.py -v

# Java Spring Boot tests
cd spring-boot
mvn test
```

### Running Specific Tests

```bash
# Python - specific test method
python -m unittest test_index.TestLambdaHandler.test_returns_500_when_dynamodb_table_env_var_not_set

# Java - specific test class
mvn test -Dtest=ProductControllerTest

# Java - specific test method
mvn test -Dtest=ProductControllerTest#testSubmitProduct_SuccessfullyInvokesLambda
```

### Code Coverage

```bash
# Python coverage
cd lambda
pytest test_index.py --cov=index --cov-report=html
# Open htmlcov/index.html in browser

# Java coverage (add jacoco plugin to pom.xml)
cd spring-boot
mvn test jacoco:report
# Open target/site/jacoco/index.html in browser
```

### Integration Testing

For integration tests against AWS:

```bash
# Deploy to test environment
terraform workspace new test
terraform apply

# Run integration tests (create these as needed)
cd tests/integration
python -m pytest test_integration.py

# Cleanup
terraform destroy
```

---

## Debugging

### Debugging Spring Boot Application

#### IntelliJ IDEA

1. Open `spring-boot` as Maven project
2. Set breakpoints in code
3. Right-click `ProductApplication.java` → Debug
4. Configure environment variables in Run Configuration

#### VS Code

1. Install Java Extension Pack
2. Create `.vscode/launch.json`:

```json
{
  "version": "0.2.0",
  "configurations": [
    {
      "type": "java",
      "name": "Debug Spring Boot",
      "request": "launch",
      "mainClass": "com.example.product.ProductApplication",
      "projectName": "product-app",
      "env": {
        "LAMBDA_FUNCTION_NAME": "your-function-name",
        "AWS_REGION": "us-east-1"
      }
    }
  ]
}
```

3. Press F5 to start debugging

#### Command Line

```bash
cd spring-boot
mvn spring-boot:run -Dspring-boot.run.jvmArguments="-Xdebug -Xrunjdwp:transport=dt_socket,server=y,suspend=y,address=5005"

# Then attach debugger to port 5005
```

### Debugging Lambda Function

#### Local Debugging

```bash
cd lambda

# Add breakpoint using debugpy
pip install debugpy

# Modify index.py temporarily:
# import debugpy
# debugpy.listen(5678)
# debugpy.wait_for_client()

# Run and attach debugger on port 5678
```

#### Remote Debugging (CloudWatch Logs)

```bash
# View Lambda logs
aws logs tail /aws/lambda/product-app-product-processor --follow

# Or use AWS Console
# CloudWatch → Logs → Log Groups → /aws/lambda/product-app-product-processor
```

#### X-Ray Tracing (Advanced)

Enable AWS X-Ray in `lambda.tf` and add:

```python
# In lambda/index.py
from aws_xray_sdk.core import xray_recorder
from aws_xray_sdk.core import patch_all

patch_all()
```

### Debugging EC2 Instance

```bash
# SSH to EC2 (get IP from terraform output)
ssh -i your-key.pem ubuntu@<ec2-public-ip>

# Check Spring Boot service
sudo systemctl status product-app
sudo journalctl -u product-app -f

# Check Nginx
sudo systemctl status nginx
sudo tail -f /var/log/nginx/access.log
sudo tail -f /var/log/nginx/error.log

# Check initialization logs
sudo tail -f /var/log/cloud-init-output.log
```

---

## Deployment

### Development Deployment

```bash
# Initialize Terraform
terraform init

# Create workspace for dev environment
terraform workspace new dev
terraform workspace select dev

# Plan changes
terraform plan -out=tfplan

# Apply changes
terraform apply tfplan

# Get outputs
terraform output
```

### Production Deployment

```bash
# Create production workspace
terraform workspace new prod
terraform workspace select prod

# Create production variables file
cat > prod.tfvars <<EOF
aws_region = "us-east-1"
project_name = "product-app-prod"
instance_type = "t3.small"
allowed_ssh_cidr = "your-office-ip/32"
EOF

# Apply with production variables
terraform apply -var-file=prod.tfvars

# Tag release
git tag -a v1.0.0 -m "Production release v1.0.0"
git push origin v1.0.0
```

### CI/CD Pipeline (Example)

Create `.github/workflows/deploy.yml`:

```yaml
name: Deploy to AWS

on:
  push:
    branches: [main]

jobs:
  test:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v3
      
      - name: Set up Python
        uses: actions/setup-python@v4
        with:
          python-version: '3.11'
      
      - name: Run Lambda tests
        run: |
          cd lambda
          pip install -r requirements-test.txt
          python -m unittest test_index.py
      
      - name: Set up Java
        uses: actions/setup-java@v3
        with:
          java-version: '17'
          distribution: 'temurin'
      
      - name: Run Spring Boot tests
        run: |
          cd spring-boot
          mvn test
  
  deploy:
    needs: test
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v3
      
      - name: Configure AWS credentials
        uses: aws-actions/configure-aws-credentials@v2
        with:
          aws-access-key-id: ${{ secrets.AWS_ACCESS_KEY_ID }}
          aws-secret-access-key: ${{ secrets.AWS_SECRET_ACCESS_KEY }}
          aws-region: us-east-1
      
      - name: Setup Terraform
        uses: hashicorp/setup-terraform@v2
      
      - name: Terraform Init
        run: terraform init
      
      - name: Terraform Apply
        run: terraform apply -auto-approve
```

### Rolling Updates

To update application code without recreating infrastructure:

```bash
# Update Spring Boot code
cd spring-boot
mvn clean package

# Upload new JAR to EC2
scp -i your-key.pem target/product-app-1.0.0.jar ubuntu@<ec2-ip>:/tmp/

# SSH and restart service
ssh -i your-key.pem ubuntu@<ec2-ip>
sudo mv /tmp/product-app-1.0.0.jar /opt/product-app/
sudo systemctl restart product-app

# Update Lambda code
cd lambda
terraform apply -target=aws_lambda_function.product_processor
```

---

## Troubleshooting

### Common Issues

#### 1. Lambda Function Timeout

**Symptom**: Lambda times out after 3 seconds

**Solution**:
```bash
# Increase timeout in lambda.tf
timeout = 30  # seconds
terraform apply
```

#### 2. Spring Boot Cannot Invoke Lambda

**Symptom**: Error: "User is not authorized to perform: lambda:InvokeFunction"

**Solution**:
- Check EC2 IAM role has correct permissions in `iam.tf`
- Verify Lambda function name is correct
- Check AWS region matches

```bash
# Verify from EC2
aws lambda get-function --function-name <function-name>
```

#### 3. DynamoDB Access Denied

**Symptom**: Lambda returns 500 error with DynamoDB permission error

**Solution**:
- Check Lambda IAM role permissions in `iam.tf`
- Verify DynamoDB table name is correct
- Check table exists

```bash
aws dynamodb describe-table --table-name product-app-products
```

#### 4. EC2 Instance Not Accessible

**Symptom**: Cannot access application via browser

**Solutions**:
```bash
# Check security group allows HTTP traffic
# Check user data script completed
ssh ubuntu@<ec2-ip>
sudo tail -f /var/log/cloud-init-output.log

# Check services are running
sudo systemctl status nginx
sudo systemctl status product-app

# Check application logs
sudo journalctl -u product-app --no-pager
```

#### 5. Build Failures

**Symptom**: `mvn package` fails

**Solution**:
```bash
# Clean and rebuild
mvn clean install -U

# Skip tests if needed (not recommended)
mvn clean package -DskipTests

# Check Java version
java -version  # Must be 17+
```

### Logging and Monitoring

#### Enable Detailed Logging

Spring Boot - Edit `application.properties`:
```properties
logging.level.root=INFO
logging.level.com.example.product=DEBUG
logging.file.name=/var/log/product-app.log
```

Lambda - Add to `index.py`:
```python
import logging
logger = logging.getLogger()
logger.setLevel(logging.DEBUG)
```

#### CloudWatch Insights Queries

```sql
-- Find Lambda errors
fields @timestamp, @message
| filter @message like /ERROR/
| sort @timestamp desc
| limit 20

-- Lambda duration statistics
stats avg(duration), max(duration), min(duration) by bin(5m)
```

---

## Project Structure

```
terraform-aws-product-app/
│
├── lambda/                          # Lambda function code
│   ├── index.py                     # Main Lambda handler
│   ├── test_index.py                # Lambda unit tests
│   └── requirements-test.txt        # Test dependencies
│
├── spring-boot/                     # Spring Boot application
│   ├── pom.xml                      # Maven configuration
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/example/product/
│   │   │   │   ├── ProductApplication.java    # Main application class
│   │   │   │   ├── ProductController.java     # Web controller
│   │   │   │   └── Product.java               # Product model
│   │   │   └── resources/
│   │   │       ├── application.properties     # Application config
│   │   │       └── templates/
│   │   │           └── product-form.html      # Thymeleaf template
│   │   └── test/
│   │       └── java/com/example/product/
│   │           └── ProductControllerTest.java # Controller tests
│   └── target/                      # Build output (gitignored)
│
├── *.tf                             # Terraform configuration files
│   ├── provider.tf                  # Provider configuration
│   ├── variables.tf                 # Input variables
│   ├── vpc.tf                       # VPC and networking
│   ├── security_groups.tf           # Security groups
│   ├── iam.tf                       # IAM roles and policies
│   ├── dynamodb.tf                  # DynamoDB table
│   ├── lambda.tf                    # Lambda function
│   ├── ec2.tf                       # EC2 instance
│   └── outputs.tf                   # Output values
│
├── user_data.sh                     # EC2 initialization script
├── .gitignore                       # Git ignore rules
├── README.md                        # Project overview
├── DEVELOPER_GUIDE.md              # This file
└── TEST_README.md                  # Testing documentation
```

### Key Files Explained

#### `lambda/index.py`
Lambda handler that processes product data and saves to DynamoDB. Contains:
- Environment variable validation
- Input field validation
- DynamoDB integration
- Error handling

#### `spring-boot/src/main/java/com/example/product/ProductController.java`
Spring Boot controller that:
- Displays product entry form
- Validates form input
- Invokes Lambda function via AWS SDK
- Handles responses and errors

#### `iam.tf`
Defines IAM roles and policies:
- EC2 instance role with Lambda invoke permissions
- Lambda execution role with DynamoDB write permissions

#### `user_data.sh`
EC2 bootstrap script that:
- Installs Java, Maven, Nginx
- Builds Spring Boot application
- Configures systemd service
- Sets up Nginx reverse proxy

---

## Best Practices

### Code Quality

1. **Follow naming conventions**
   - Java: CamelCase for classes, camelCase for methods
   - Python: snake_case for functions and variables
   - Terraform: snake_case for resources

2. **Write unit tests** for all new features

3. **Use meaningful commit messages**
   ```bash
   git commit -m "feat: add product validation logic"
   git commit -m "fix: resolve Lambda timeout issue"
   git commit -m "docs: update developer guide"
   ```

4. **Code review** before merging to main

### Security

1. **Never commit secrets** - use environment variables or AWS Secrets Manager
2. **Restrict security groups** to minimum required access
3. **Use IAM roles** instead of access keys when possible
4. **Enable encryption** for sensitive data
5. **Regularly update dependencies** for security patches

### Performance

1. **Optimize Lambda cold starts** - minimize dependencies
2. **Use connection pooling** for database connections
3. **Enable caching** where appropriate
4. **Monitor metrics** - set up CloudWatch alarms
5. **Right-size resources** - adjust EC2 instance types based on load

---

## Additional Resources

### Documentation Links

- [Spring Boot Documentation](https://spring.io/projects/spring-boot)
- [AWS Lambda Python Documentation](https://docs.aws.amazon.com/lambda/latest/dg/lambda-python.html)
- [AWS SDK for Java](https://docs.aws.amazon.com/sdk-for-java/latest/developer-guide/)
- [Terraform AWS Provider](https://registry.terraform.io/providers/hashicorp/aws/latest/docs)
- [DynamoDB Developer Guide](https://docs.aws.amazon.com/dynamodb/latest/developerguide/)

### Support

For questions or issues:
1. Check this guide and TEST_README.md
2. Review CloudWatch logs
3. Contact the team lead
4. Create an issue in the repository

---

## Contributing

1. Fork the repository
2. Create a feature branch (`git checkout -b feature/amazing-feature`)
3. Commit your changes with tests
4. Push to the branch (`git push origin feature/amazing-feature`)
5. Open a Pull Request

---

**Last Updated**: 2024-01-15  
**Version**: 1.0.0
