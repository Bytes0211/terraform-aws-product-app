# Unit Tests Documentation

This document describes the unit tests created for the Product Application.

## Test Coverage

### Lambda Function Tests (`lambda/test_index.py`)

Tests for the Python Lambda function that handles product data and saves to DynamoDB:

1. **test_returns_500_when_dynamodb_table_env_var_not_set**
   - Verifies that the Lambda returns a 500 error when `DYNAMODB_TABLE` environment variable is not set
   - Ensures proper error message is returned

2. **test_returns_400_when_productName_missing**
   - Validates that a 400 error is returned when `productName` is missing from the input

3. **test_returns_400_when_productId_missing**
   - Validates that a 400 error is returned when `productId` is missing from the input

4. **test_returns_400_when_salesPrice_missing**
   - Validates that a 400 error is returned when `salesPrice` is missing from the input

5. **test_returns_400_when_date_missing**
   - Validates that a 400 error is returned when `date` is missing from the input

6. **test_returns_400_when_salesperson_missing**
   - Validates that a 400 error is returned when `salesperson` is missing from the input

7. **test_successfully_saves_product_and_returns_200**
   - Tests the happy path: valid product data is successfully saved to DynamoDB
   - Verifies 200 status code is returned
   - Confirms all product fields are properly saved
   - Validates response contains success message and product ID

8. **test_handles_event_with_body_field**
   - Tests Lambda handling of API Gateway event format (with body field)

9. **test_handles_string_event**
   - Tests Lambda handling of JSON string events

### ProductController Tests (`spring-boot/src/test/java/com/example/product/ProductControllerTest.java`)

Tests for the Spring Boot controller that invokes the Lambda function:

1. **testShowForm**
   - Verifies the product form is displayed correctly with a new Product instance

2. **testSubmitProduct_SuccessfullyInvokesLambda**
   - Tests that ProductController correctly invokes Lambda with product data
   - Verifies all product fields are included in the Lambda payload
   - Confirms success message is displayed on successful invocation
   - Validates the Lambda function name and payload are correct

3. **testSubmitProduct_HandlesLambdaInvocationError**
   - Tests error handling when Lambda invocation fails
   - Verifies appropriate error message is displayed
   - Ensures product data is preserved in the form

4. **testSubmitProduct_HandlesJsonProcessingError**
   - Tests handling of JSON serialization errors

5. **testSubmitProduct_PreservesProductDataOnError**
   - Verifies that user-entered product data is preserved when errors occur
   - Ensures users don't lose their input on errors

6. **testSubmitProduct_AllFieldsAreIncludedInLambdaPayload**
   - Validates that all required fields (productName, productId, salesPrice, date, salesperson) are sent to Lambda

## Running the Tests

### Python Lambda Tests

```bash
# Navigate to lambda directory
cd lambda

# Install test dependencies
pip install -r requirements-test.txt

# Run tests with unittest
python -m unittest test_index.py

# Or run with pytest (if preferred)
pytest test_index.py -v

# Run with coverage
pytest test_index.py --cov=index --cov-report=html
```

### Java Spring Boot Tests

```bash
# Navigate to spring-boot directory
cd spring-boot

# Run tests with Maven
mvn test

# Run specific test class
mvn test -Dtest=ProductControllerTest

# Run tests with coverage
mvn test jacoco:report
```

## Test Results Interpretation

### Expected Outcomes

All tests should pass, validating:
- ✅ Lambda properly validates environment variables
- ✅ Lambda properly validates all required input fields
- ✅ Lambda successfully saves valid products to DynamoDB
- ✅ ProductController correctly invokes Lambda with product data
- ✅ ProductController handles Lambda errors gracefully
- ✅ User input is preserved on errors for better UX

## Test Mocking Strategy

### Python Tests
- Uses `unittest.mock` to mock AWS DynamoDB resources
- Mocks environment variables using `@patch.dict(os.environ, ...)`
- Isolates Lambda function logic from AWS dependencies

### Java Tests
- Uses Mockito for mocking AWS Lambda client
- Uses `ReflectionTestUtils` to inject test configuration
- Creates anonymous inner classes to override controller methods for testing
- Captures method arguments to verify correct Lambda invocation

## CI/CD Integration

These tests can be integrated into CI/CD pipelines:

```yaml
# Example GitHub Actions workflow
- name: Run Lambda Tests
  run: |
    cd lambda
    pip install -r requirements-test.txt
    python -m unittest test_index.py

- name: Run Spring Boot Tests
  run: |
    cd spring-boot
    mvn test
```

## Additional Notes

- Tests are independent and can run in any order
- No actual AWS resources are required for testing
- All external dependencies are mocked
- Tests follow AAA pattern: Arrange, Act, Assert
