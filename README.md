# AWS Product Management Application - Terraform Infrastructure

This Terraform project creates a complete AWS infrastructure for a product management application with the following components:

## Architecture

### Networking
- **VPC** with DNS support enabled
- **Public Subnet** (10.0.1.0/24) with Internet Gateway
- **Private Subnet** (10.0.2.0/24) with NAT Gateway
- **Route Tables** configured for public and private subnets
- **Security Groups** for EC2 and Lambda functions

### Compute & Application
- **EC2 Instance** (t2.micro, Ubuntu 22.04) in the public subnet
  - Elastic IP attached
  - Nginx web server as reverse proxy
  - Java 17 and Maven installed
  - Spring Boot application running on port 8080
  - IAM role with Lambda invoke permissions

### Serverless & Storage
- **Lambda Function** (Python 3.11) in the private subnet
  - Processes product data and saves to DynamoDB
  - VPC-enabled with proper security group
  - IAM role with DynamoDB write permissions
- **DynamoDB Table** for storing product information
  - Pay-per-request billing mode
  - Composite key: productId (hash) + date (range)

## Application Features

The Spring Boot web application provides a form to enter:
- Product Name
- Product ID
- Sales Price
- Date
- Salesperson

When submitted, the application invokes the Lambda function which saves the data to DynamoDB.

## Prerequisites

- AWS CLI configured with appropriate credentials
- Terraform >= 1.0
- AWS account with permissions to create VPC, EC2, Lambda, DynamoDB, and IAM resources

## Deployment

1. **Initialize Terraform:**
   ```bash
   terraform init
   ```

2. **Review the plan:**
   ```bash
   terraform plan
   ```

3. **Apply the configuration:**
   ```bash
   terraform apply
   ```

4. **Get the application URL:**
   ```bash
   terraform output application_url
   ```

## Post-Deployment

After deployment completes (approximately 5-10 minutes for EC2 user data to finish):

1. Visit the application URL from the terraform output
2. You should see the Product Entry Form
3. Fill in the form and submit to test the integration

## Monitoring

- **EC2 User Data Logs:** `/var/log/cloud-init-output.log`
- **Spring Boot Logs:** Check systemd service: `sudo systemctl status product-app`
- **Lambda Logs:** CloudWatch Logs: `/aws/lambda/product-app-product-processor`
- **DynamoDB Table:** AWS Console > DynamoDB > Tables > product-app-products

## Customization

Edit `variables.tf` to customize:
- `aws_region` - AWS region (default: us-east-1)
- `vpc_cidr` - VPC CIDR block
- `public_subnet_cidr` - Public subnet CIDR
- `private_subnet_cidr` - Private subnet CIDR
- `instance_type` - EC2 instance type (default: t2.micro)
- `allowed_ssh_cidr` - CIDR blocks allowed to SSH to EC2

## Cleanup

To destroy all resources:
```bash
terraform destroy
```

## Security Notes

- The default SSH security group allows access from 0.0.0.0/0. Update `allowed_ssh_cidr` variable to restrict access.
- Consider adding HTTPS/SSL certificate for production use.
- DynamoDB table is in the same region as other resources and accessed via AWS SDK.
- Lambda function runs in VPC for security but has internet access via NAT Gateway.

## Cost Estimation

Free tier eligible resources:
- EC2 t2.micro instance
- DynamoDB (25 GB storage, 25 WCU/RCU)
- Lambda (1M requests/month)

Costs may apply for:
- NAT Gateway (~$0.045/hour + data transfer)
- Elastic IP (when not associated)
- Data transfer
- Additional usage beyond free tier

## File Structure

```
.
├── provider.tf           # Terraform and AWS provider configuration
├── variables.tf          # Input variables
├── vpc.tf               # VPC, subnets, IGW, NAT, route tables
├── security_groups.tf   # Security groups for EC2 and Lambda
├── dynamodb.tf          # DynamoDB table
├── iam.tf               # IAM roles and policies
├── lambda.tf            # Lambda function configuration
├── ec2.tf               # EC2 instance configuration
├── user_data.sh         # EC2 initialization script
├── outputs.tf           # Output values
├── lambda/
│   └── index.py         # Lambda function code
└── spring-boot/         # Spring Boot application source
    ├── pom.xml
    └── src/
        └── main/
            ├── java/com/example/product/
            │   ├── ProductApplication.java
            │   ├── Product.java
            │   └── ProductController.java
            └── resources/
                ├── application.properties
                └── templates/
                    └── product-form.html
```
