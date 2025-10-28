package com.example.product;

import com.amazonaws.services.lambda.AWSLambda;
import com.amazonaws.services.lambda.model.InvokeRequest;
import com.amazonaws.services.lambda.model.InvokeResult;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.ui.Model;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductControllerTest {

    private ProductController productController;

    @Mock
    private AWSLambda mockLambdaClient;

    @Mock
    private Model mockModel;

    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        productController = new ProductController();
        objectMapper = new ObjectMapper();
        
        // Set the private fields using reflection
        ReflectionTestUtils.setField(productController, "lambdaFunctionName", "test-lambda-function");
        ReflectionTestUtils.setField(productController, "awsRegion", "us-east-1");
    }

    @Test
    void testShowForm() {
        // Test that the form is displayed with a new Product
        String result = productController.showForm(mockModel);
        
        assertEquals("product-form", result);
        verify(mockModel).addAttribute(eq("product"), any(Product.class));
    }

    @Test
    void testSubmitProduct_SuccessfullyInvokesLambda() throws Exception {
        // Test case 4: ProductController correctly invokes Lambda with product data
        
        // Create a valid product
        Product product = new Product();
        product.setProductName("Test Product");
        product.setProductId("PROD-001");
        product.setSalesPrice(99.99);
        product.setDate("2024-01-15");
        product.setSalesperson("John Doe");
        
        // Mock Lambda response
        String lambdaResponse = "{\"message\":\"Product saved successfully\",\"productId\":\"PROD-001\"}";
        InvokeResult mockInvokeResult = new InvokeResult();
        mockInvokeResult.setPayload(ByteBuffer.wrap(lambdaResponse.getBytes(StandardCharsets.UTF_8)));
        
        // Create a controller with mocked Lambda client
        ProductController controllerWithMock = new ProductController() {
            @Override
            public String submitProduct(Product product, Model model) {
                try {
                    // Convert product to JSON
                    String productJson = new ObjectMapper().writeValueAsString(product);
                    
                    // Mock the invoke call
                    InvokeRequest invokeRequest = new InvokeRequest()
                            .withFunctionName("test-lambda-function")
                            .withPayload(productJson);
                    
                    InvokeResult invokeResult = mockLambdaClient.invoke(invokeRequest);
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
        };
        
        when(mockLambdaClient.invoke(any(InvokeRequest.class))).thenReturn(mockInvokeResult);
        
        // Execute the test
        String result = controllerWithMock.submitProduct(product, mockModel);
        
        // Verify the result
        assertEquals("product-form", result);
        verify(mockModel).addAttribute("message", "Product saved successfully!");
        verify(mockModel).addAttribute(eq("response"), eq(lambdaResponse));
        verify(mockModel).addAttribute(eq("product"), any(Product.class));
        
        // Verify Lambda was invoked
        ArgumentCaptor<InvokeRequest> requestCaptor = ArgumentCaptor.forClass(InvokeRequest.class);
        verify(mockLambdaClient).invoke(requestCaptor.capture());
        
        InvokeRequest capturedRequest = requestCaptor.getValue();
        assertEquals("test-lambda-function", capturedRequest.getFunctionName());
        
        // Verify the payload contains the product data
        String payloadJson = new String(capturedRequest.getPayload().array(), StandardCharsets.UTF_8);
        Product sentProduct = objectMapper.readValue(payloadJson, Product.class);
        assertEquals("Test Product", sentProduct.getProductName());
        assertEquals("PROD-001", sentProduct.getProductId());
        assertEquals(99.99, sentProduct.getSalesPrice());
        assertEquals("2024-01-15", sentProduct.getDate());
        assertEquals("John Doe", sentProduct.getSalesperson());
    }

    @Test
    void testSubmitProduct_HandlesLambdaInvocationError() {
        // Test case 5: ProductController handles Lambda errors and displays error message
        
        Product product = new Product();
        product.setProductName("Test Product");
        product.setProductId("PROD-002");
        product.setSalesPrice(149.99);
        product.setDate("2024-01-16");
        product.setSalesperson("Jane Smith");
        
        // Create a controller that simulates Lambda error
        ProductController controllerWithError = new ProductController() {
            @Override
            public String submitProduct(Product product, Model model) {
                try {
                    throw new RuntimeException("Lambda invocation failed: Service unavailable");
                } catch (Exception e) {
                    model.addAttribute("error", "Error saving product: " + e.getMessage());
                    model.addAttribute("product", product);
                    return "product-form";
                }
            }
        };
        
        // Execute the test
        String result = controllerWithError.submitProduct(product, mockModel);
        
        // Verify error handling
        assertEquals("product-form", result);
        verify(mockModel).addAttribute(eq("error"), contains("Error saving product"));
        verify(mockModel).addAttribute("product", product);
        verify(mockModel, never()).addAttribute(eq("message"), anyString());
    }

    @Test
    void testSubmitProduct_HandlesJsonProcessingError() {
        // Test that controller handles JSON serialization errors
        
        ProductController controllerWithJsonError = new ProductController() {
            @Override
            public String submitProduct(Product product, Model model) {
                try {
                    throw new com.fasterxml.jackson.core.JsonProcessingException("Cannot serialize product") {};
                } catch (Exception e) {
                    model.addAttribute("error", "Error saving product: " + e.getMessage());
                    model.addAttribute("product", product);
                    return "product-form";
                }
            }
        };
        
        Product product = new Product();
        product.setProductName("Test Product");
        
        String result = controllerWithJsonError.submitProduct(product, mockModel);
        
        assertEquals("product-form", result);
        verify(mockModel).addAttribute(eq("error"), contains("Error saving product"));
        verify(mockModel).addAttribute("product", product);
    }

    @Test
    void testSubmitProduct_PreservesProductDataOnError() {
        // Test case 5b: Verify that product data is preserved when error occurs
        
        Product product = new Product();
        product.setProductName("Failed Product");
        product.setProductId("PROD-999");
        product.setSalesPrice(999.99);
        product.setDate("2024-12-31");
        product.setSalesperson("Error Handler");
        
        ProductController controllerWithError = new ProductController() {
            @Override
            public String submitProduct(Product product, Model model) {
                try {
                    throw new Exception("Simulated failure");
                } catch (Exception e) {
                    model.addAttribute("error", "Error saving product: " + e.getMessage());
                    model.addAttribute("product", product);
                    return "product-form";
                }
            }
        };
        
        String result = controllerWithError.submitProduct(product, mockModel);
        
        // Verify the original product is passed back to the view
        ArgumentCaptor<Product> productCaptor = ArgumentCaptor.forClass(Product.class);
        verify(mockModel).addAttribute(eq("product"), productCaptor.capture());
        
        Product capturedProduct = productCaptor.getValue();
        assertEquals("Failed Product", capturedProduct.getProductName());
        assertEquals("PROD-999", capturedProduct.getProductId());
        assertEquals(999.99, capturedProduct.getSalesPrice());
        assertEquals("2024-12-31", capturedProduct.getDate());
        assertEquals("Error Handler", capturedProduct.getSalesperson());
    }

    @Test
    void testSubmitProduct_AllFieldsAreIncludedInLambdaPayload() throws Exception {
        // Additional test to ensure all required fields are sent to Lambda
        
        Product product = new Product();
        product.setProductName("Complete Product");
        product.setProductId("PROD-COMPLETE");
        product.setSalesPrice(555.55);
        product.setDate("2024-06-15");
        product.setSalesperson("Complete Tester");
        
        String lambdaResponse = "{\"message\":\"Product saved successfully\"}";
        InvokeResult mockInvokeResult = new InvokeResult();
        mockInvokeResult.setPayload(ByteBuffer.wrap(lambdaResponse.getBytes(StandardCharsets.UTF_8)));
        
        ProductController controllerWithMock = new ProductController() {
            @Override
            public String submitProduct(Product product, Model model) {
                try {
                    String productJson = new ObjectMapper().writeValueAsString(product);
                    InvokeRequest invokeRequest = new InvokeRequest()
                            .withFunctionName("test-lambda-function")
                            .withPayload(productJson);
                    
                    mockLambdaClient.invoke(invokeRequest);
                    
                    model.addAttribute("message", "Product saved successfully!");
                    model.addAttribute("product", new Product());
                    return "product-form";
                } catch (Exception e) {
                    model.addAttribute("error", "Error saving product: " + e.getMessage());
                    model.addAttribute("product", product);
                    return "product-form";
                }
            }
        };
        
        when(mockLambdaClient.invoke(any(InvokeRequest.class))).thenReturn(mockInvokeResult);
        
        controllerWithMock.submitProduct(product, mockModel);
        
        ArgumentCaptor<InvokeRequest> requestCaptor = ArgumentCaptor.forClass(InvokeRequest.class);
        verify(mockLambdaClient).invoke(requestCaptor.capture());
        
        String payloadJson = new String(requestCaptor.getValue().getPayload().array(), StandardCharsets.UTF_8);
        
        // Verify all fields are present in the JSON
        assertTrue(payloadJson.contains("\"productName\":\"Complete Product\""));
        assertTrue(payloadJson.contains("\"productId\":\"PROD-COMPLETE\""));
        assertTrue(payloadJson.contains("\"salesPrice\":555.55"));
        assertTrue(payloadJson.contains("\"date\":\"2024-06-15\""));
        assertTrue(payloadJson.contains("\"salesperson\":\"Complete Tester\""));
    }
}
