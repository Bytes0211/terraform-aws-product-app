# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Added
- Comprehensive unit tests for Lambda function and ProductController
- Developer guide with local development setup instructions
- Quick reference card for common commands
- Test documentation (TEST_README.md)
- Python test requirements file
- Enhanced .gitignore for development files

### Changed
- Updated pom.xml with test dependencies (JUnit, Mockito)

### Fixed
- N/A

## [1.0.0] - 2024-01-15

### Added
- Initial project setup with Terraform
- VPC with public and private subnets
- EC2 instance with Spring Boot application
- Lambda function for product processing
- DynamoDB table for product storage
- IAM roles and security groups
- Nginx reverse proxy configuration
- Product entry web form
- Spring Boot application with Thymeleaf templates
- Lambda integration via AWS SDK

### Infrastructure
- VPC (10.0.0.0/16)
- Public subnet (10.0.1.0/24) with Internet Gateway
- Private subnet (10.0.2.0/24) with NAT Gateway
- EC2 t2.micro instance running Ubuntu 22.04
- Lambda function (Python 3.11)
- DynamoDB table with composite key (productId + date)

### Documentation
- README.md with architecture overview
- Deployment instructions
- Basic troubleshooting guide

---

## Types of Changes

- **Added** - New features
- **Changed** - Changes in existing functionality
- **Deprecated** - Soon-to-be removed features
- **Removed** - Removed features
- **Fixed** - Bug fixes
- **Security** - Vulnerability fixes

---

[Unreleased]: https://github.com/username/repo/compare/v1.0.0...HEAD
[1.0.0]: https://github.com/username/repo/releases/tag/v1.0.0
