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

    @Value("${lambda.function.name}")
    private String lambdaFunctionName;

    @Value("${aws.region}")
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
            // Create Lambda client
            AWSLambda lambdaClient = AWSLambdaClientBuilder.standard()
                    .withRegion(awsRegion)
                    .build();

            // Convert product to JSON
            String productJson = objectMapper.writeValueAsString(product);

            // Invoke Lambda function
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
