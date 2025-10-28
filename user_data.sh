#!/bin/bash
set -e

# Update system
apt-get update
apt-get upgrade -y

# Install nginx
apt-get install -y nginx

# Install Java 17
apt-get install -y openjdk-17-jdk

# Install Maven
apt-get install -y maven

# Install git and unzip
apt-get install -y git unzip

# Create application directory
mkdir -p /opt/product-app
cd /opt/product-app

# Create Spring Boot application files
cat > pom.xml << 'POMPOM'
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 
         https://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>
    
    <parent>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-parent</artifactId>
        <version>3.2.0</version>
        <relativePath/>
    </parent>
    
    <groupId>com.example</groupId>
    <artifactId>product-app</artifactId>
    <version>1.0.0</version>
    <name>Product Application</name>
    <description>Product entry application with AWS Lambda integration</description>
    
    <properties>
        <java.version>17</java.version>
        <aws.sdk.version>1.12.600</aws.sdk.version>
    </properties>
    
    <dependencies>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-web</artifactId>
        </dependency>
        
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-thymeleaf</artifactId>
        </dependency>
        
        <dependency>
            <groupId>com.amazonaws</groupId>
            <artifactId>aws-java-sdk-lambda</artifactId>
            <version>${aws.sdk.version}</version>
        </dependency>
        
        <dependency>
            <groupId>com.amazonaws</groupId>
            <artifactId>aws-java-sdk-core</artifactId>
            <version>${aws.sdk.version}</version>
        </dependency>
        
        <dependency>
            <groupId>com.fasterxml.jackson.core</groupId>
            <artifactId>jackson-databind</artifactId>
        </dependency>
    </dependencies>
    
    <build>
        <plugins>
            <plugin>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-maven-plugin</artifactId>
            </plugin>
        </plugins>
    </build>
</project>
POMPOM

# Create directory structure
mkdir -p src/main/java/com/example/product
mkdir -p src/main/resources/templates

# Create ProductApplication.java
cat > src/main/java/com/example/product/ProductApplication.java << 'JAVAAPP'
package com.example.product;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class ProductApplication {
    public static void main(String[] args) {
        SpringApplication.run(ProductApplication.class, args);
    }
}
JAVAAPP

# Create Product.java
cat > src/main/java/com/example/product/Product.java << 'JAVAPROD'
package com.example.product;

public class Product {
    private String productName;
    private String productId;
    private Double salesPrice;
    private String date;
    private String salesperson;

    public Product() {
    }

    public Product(String productName, String productId, Double salesPrice, String date, String salesperson) {
        this.productName = productName;
        this.productId = productId;
        this.salesPrice = salesPrice;
        this.date = date;
        this.salesperson = salesperson;
    }

    public String getProductName() { return productName; }
    public void setProductName(String productName) { this.productName = productName; }
    public String getProductId() { return productId; }
    public void setProductId(String productId) { this.productId = productId; }
    public Double getSalesPrice() { return salesPrice; }
    public void setSalesPrice(Double salesPrice) { this.salesPrice = salesPrice; }
    public String getDate() { return date; }
    public void setDate(String date) { this.date = date; }
    public String getSalesperson() { return salesperson; }
    public void setSalesperson(String salesperson) { this.salesperson = salesperson; }
}
JAVAPROD

# Create ProductController.java
cat > src/main/java/com/example/product/ProductController.java << 'JAVACTRL'
package com.example.product;

import com.amazonaws.services.lambda.AWSLambda;
import com.amazonaws.services.lambda.AWSLambdaClientBuilder;
import com.amazonaws.services.lambda.model.InvokeRequest;
import com.amazonaws.services.lambda.model.InvokeResult;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

import java.nio.charset.StandardCharsets;

@Controller
public class ProductController {

    @Value("$${lambda.function.name}")
    private String lambdaFunctionName;

    @Value("$${aws.region}")
    private String awsRegion;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @GetMapping("/")
    public String showForm(Model model) {
        model.addAttribute("product", new Product());
        return "product-form";
    }

    @PostMapping("/product")
    public String submitProduct(@ModelAttribute Product product, Model model) {
        try {
            AWSLambda lambdaClient = AWSLambdaClientBuilder.standard()
                    .withRegion(awsRegion)
                    .build();

            String productJson = objectMapper.writeValueAsString(product);

            InvokeRequest invokeRequest = new InvokeRequest()
                    .withFunctionName(lambdaFunctionName)
                    .withPayload(productJson);

            InvokeResult invokeResult = lambdaClient.invoke(invokeRequest);
            String response = new String(invokeResult.getPayload().array(), StandardCharsets.UTF_8);

            model.addAttribute("message", "Product saved successfully!");
            model.addAttribute("response", response);
            model.addAttribute("product", new Product());
            return "product-form";

        } catch (Exception e) {
            model.addAttribute("error", "Error saving product: " + e.getMessage());
            model.addAttribute("product", product);
            return "product-form";
        }
    }
}
JAVACTRL

# Create application.properties
cat > src/main/resources/application.properties << 'PROPS'
server.port=8080
spring.application.name=product-app
lambda.function.name=${lambda_function_name}
aws.region=${aws_region}
PROPS

# Create HTML template
cat > src/main/resources/templates/product-form.html << 'HTMLFORM'
<!DOCTYPE html>
<html xmlns:th="http://www.thymeleaf.org">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Product Entry</title>
    <style>
        body {
            font-family: Arial, sans-serif;
            max-width: 600px;
            margin: 50px auto;
            padding: 20px;
            background-color: #f4f4f4;
        }
        .container {
            background-color: white;
            padding: 30px;
            border-radius: 8px;
            box-shadow: 0 2px 4px rgba(0,0,0,0.1);
        }
        h1 {
            color: #333;
            text-align: center;
        }
        .form-group {
            margin-bottom: 15px;
        }
        label {
            display: block;
            margin-bottom: 5px;
            color: #555;
            font-weight: bold;
        }
        input[type="text"],
        input[type="number"],
        input[type="date"] {
            width: 100%;
            padding: 10px;
            border: 1px solid #ddd;
            border-radius: 4px;
            box-sizing: border-box;
        }
        button {
            width: 100%;
            padding: 12px;
            background-color: #4CAF50;
            color: white;
            border: none;
            border-radius: 4px;
            cursor: pointer;
            font-size: 16px;
            margin-top: 10px;
        }
        button:hover {
            background-color: #45a049;
        }
        .message {
            padding: 10px;
            margin-bottom: 15px;
            border-radius: 4px;
        }
        .success {
            background-color: #d4edda;
            color: #155724;
            border: 1px solid #c3e6cb;
        }
        .error {
            background-color: #f8d7da;
            color: #721c24;
            border: 1px solid #f5c6cb;
        }
    </style>
</head>
<body>
    <div class="container">
        <h1>Product Entry Form</h1>
        
        <div th:if="$${message}" class="message success" th:text="$${message}"></div>
        <div th:if="$${error}" class="message error" th:text="$${error}"></div>
        
        <form action="#" th:action="@{/product}" th:object="$${product}" method="post">
            <div class="form-group">
                <label for="productName">Product Name:</label>
                <input type="text" id="productName" th:field="*{productName}" required />
            </div>
            
            <div class="form-group">
                <label for="productId">Product ID:</label>
                <input type="text" id="productId" th:field="*{productId}" required />
            </div>
            
            <div class="form-group">
                <label for="salesPrice">Sales Price:</label>
                <input type="number" id="salesPrice" th:field="*{salesPrice}" step="0.01" required />
            </div>
            
            <div class="form-group">
                <label for="date">Date:</label>
                <input type="date" id="date" th:field="*{date}" required />
            </div>
            
            <div class="form-group">
                <label for="salesperson">Salesperson:</label>
                <input type="text" id="salesperson" th:field="*{salesperson}" required />
            </div>
            
            <button type="submit">Save Product</button>
        </form>
    </div>
</body>
</html>
HTMLFORM

# Build the Spring Boot application
mvn clean package -DskipTests

# Create systemd service
cat > /etc/systemd/system/product-app.service << 'SERVICE'
[Unit]
Description=Product Application
After=network.target

[Service]
Type=simple
User=root
WorkingDirectory=/opt/product-app
ExecStart=/usr/bin/java -jar /opt/product-app/target/product-app-1.0.0.jar
Restart=on-failure
Environment="LAMBDA_FUNCTION_NAME=${lambda_function_name}"
Environment="AWS_REGION=${aws_region}"

[Install]
WantedBy=multi-user.target
SERVICE

# Enable and start the service
systemctl daemon-reload
systemctl enable product-app
systemctl start product-app

# Configure nginx as reverse proxy
cat > /etc/nginx/sites-available/product-app << 'NGINX'
server {
    listen 80;
    server_name _;

    location / {
        proxy_pass http://localhost:8080;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;
    }
}
NGINX

# Enable nginx site
ln -sf /etc/nginx/sites-available/product-app /etc/nginx/sites-enabled/
rm -f /etc/nginx/sites-enabled/default

# Test and restart nginx
nginx -t
systemctl restart nginx
systemctl enable nginx

echo "Deployment complete!"
