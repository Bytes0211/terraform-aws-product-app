# Quick Reference - Product Management Application

## Essential Commands

### Initial Setup

```bash
# Clone and setup
git clone <repo-url> && cd terraform-aws-product-app
python3 -m venv venv && source venv/bin/activate
pip install boto3 && cd lambda && pip install -r requirements-test.txt && cd ..

# Configure AWS
aws configure
```

### Local Development

```bash
# Run Spring Boot locally
cd spring-boot
export LAMBDA_FUNCTION_NAME=your-function-name AWS_REGION=us-east-1
mvn spring-boot:run
# Access: http://localhost:8080

# Test Lambda locally
cd lambda
export DYNAMODB_TABLE=test-table
python -m unittest test_index.py
```

### Testing

```bash
# Run all tests
cd lambda && python -m unittest test_index.py
cd spring-boot && mvn test

# Run specific test
python -m unittest test_index.TestLambdaHandler.test_returns_500_when_dynamodb_table_env_var_not_set
mvn test -Dtest=ProductControllerTest#testSubmitProduct_SuccessfullyInvokesLambda

# Coverage
cd lambda && pytest test_index.py --cov=index --cov-report=html
cd spring-boot && mvn test jacoco:report
```

### Deployment

```bash
# Deploy to AWS
terraform init
terraform plan
terraform apply
terraform output application_url

# Destroy
terraform destroy
```

### Debugging

```bash
# View Lambda logs
aws logs tail /aws/lambda/product-app-product-processor --follow

# SSH to EC2
ssh -i key.pem ubuntu@$(terraform output -raw ec2_public_ip)

# Check services on EC2
sudo systemctl status product-app
sudo systemctl status nginx
sudo journalctl -u product-app -f
sudo tail -f /var/log/cloud-init-output.log
```

### Build Commands

```bash
# Build Spring Boot
cd spring-boot && mvn clean package

# Package Lambda (manual)
cd lambda && zip -r function.zip index.py
```

## Project Structure

```
terraform-aws-product-app/
├── lambda/               # Python Lambda function
│   ├── index.py         # Handler
│   └── test_index.py    # Tests
├── spring-boot/         # Java web app
│   ├── pom.xml
│   └── src/
│       ├── main/java/   # Application code
│       └── test/java/   # Tests
├── *.tf                 # Terraform configs
└── user_data.sh        # EC2 init script
```

## Common Issues

| Issue | Solution |
|-------|----------|
| Lambda timeout | Increase `timeout` in `lambda.tf` |
| Can't invoke Lambda | Check IAM role in `iam.tf` |
| EC2 not accessible | Check security group, wait for user_data |
| Build fails | `mvn clean install -U` |
| Python import error | `source venv/bin/activate` |

## URLs & Endpoints

- **Application**: `http://<ec2-public-ip>`
- **Spring Boot**: `http://localhost:8080` (local)
- **CloudWatch Logs**: `/aws/lambda/product-app-product-processor`
- **DynamoDB Table**: `product-app-products`

## Environment Variables

### Spring Boot
- `LAMBDA_FUNCTION_NAME` - Lambda function name
- `AWS_REGION` - AWS region

### Lambda
- `DYNAMODB_TABLE` - DynamoDB table name

## Key Files

- `lambda/index.py` - Lambda handler
- `ProductController.java` - Spring controller
- `iam.tf` - IAM roles & permissions
- `user_data.sh` - EC2 setup script
- `application.properties` - Spring config

## Useful AWS Commands

```bash
# Check Lambda
aws lambda get-function --function-name product-app-product-processor

# Check DynamoDB
aws dynamodb describe-table --table-name product-app-products
aws dynamodb scan --table-name product-app-products

# Check EC2
aws ec2 describe-instances --filters "Name=tag:Name,Values=product-app-web-server"
```

## Testing Checklist

- [ ] Python Lambda tests pass
- [ ] Java Spring Boot tests pass
- [ ] Application builds successfully
- [ ] Can access application URL
- [ ] Form submits successfully
- [ ] Data appears in DynamoDB
- [ ] Lambda logs show success
- [ ] No error messages

## Documentation

- **Developer Guide**: `DEVELOPER_GUIDE.md`
- **Testing Guide**: `TEST_README.md`
- **Project README**: `README.md`

---

**Tip**: For detailed information, see `DEVELOPER_GUIDE.md`
