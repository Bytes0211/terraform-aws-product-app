import json
import unittest
from unittest.mock import patch, MagicMock
import os
import sys

# Add the lambda directory to the path
sys.path.insert(0, os.path.dirname(__file__))

import index


class TestLambdaHandler(unittest.TestCase):
    
    def setUp(self):
        """Set up test fixtures before each test method."""
        # Clear the table_name global variable
        index.table_name = None
    
    @patch.dict(os.environ, {}, clear=True)
    @patch('index.dynamodb')
    def test_returns_500_when_dynamodb_table_env_var_not_set(self, mock_dynamodb):
        """Test case 1: Lambda returns 500 error if DYNAMODB_TABLE is not set."""
        event = {
            'productName': 'Test Product',
            'productId': 'PROD-001',
            'salesPrice': 99.99,
            'date': '2024-01-15',
            'salesperson': 'John Doe'
        }
        context = {}
        
        result = index.lambda_handler(event, context)
        
        self.assertEqual(result['statusCode'], 500)
        body = json.loads(result['body'])
        self.assertIn('error', body)
        self.assertIn('DynamoDB table name not configured', body['error'])
    
    @patch.dict(os.environ, {'DYNAMODB_TABLE': 'test-products-table'})
    @patch('index.dynamodb')
    def test_returns_400_when_productName_missing(self, mock_dynamodb):
        """Test case 2a: Lambda returns 400 error when productName is missing."""
        event = {
            'productId': 'PROD-001',
            'salesPrice': 99.99,
            'date': '2024-01-15',
            'salesperson': 'John Doe'
        }
        context = {}
        
        result = index.lambda_handler(event, context)
        
        self.assertEqual(result['statusCode'], 400)
        body = json.loads(result['body'])
        self.assertIn('error', body)
        self.assertIn('Missing required field: productName', body['error'])
    
    @patch.dict(os.environ, {'DYNAMODB_TABLE': 'test-products-table'})
    @patch('index.dynamodb')
    def test_returns_400_when_productId_missing(self, mock_dynamodb):
        """Test case 2b: Lambda returns 400 error when productId is missing."""
        event = {
            'productName': 'Test Product',
            'salesPrice': 99.99,
            'date': '2024-01-15',
            'salesperson': 'John Doe'
        }
        context = {}
        
        result = index.lambda_handler(event, context)
        
        self.assertEqual(result['statusCode'], 400)
        body = json.loads(result['body'])
        self.assertIn('error', body)
        self.assertIn('Missing required field: productId', body['error'])
    
    @patch.dict(os.environ, {'DYNAMODB_TABLE': 'test-products-table'})
    @patch('index.dynamodb')
    def test_returns_400_when_salesPrice_missing(self, mock_dynamodb):
        """Test case 2c: Lambda returns 400 error when salesPrice is missing."""
        event = {
            'productName': 'Test Product',
            'productId': 'PROD-001',
            'date': '2024-01-15',
            'salesperson': 'John Doe'
        }
        context = {}
        
        result = index.lambda_handler(event, context)
        
        self.assertEqual(result['statusCode'], 400)
        body = json.loads(result['body'])
        self.assertIn('error', body)
        self.assertIn('Missing required field: salesPrice', body['error'])
    
    @patch.dict(os.environ, {'DYNAMODB_TABLE': 'test-products-table'})
    @patch('index.dynamodb')
    def test_returns_400_when_date_missing(self, mock_dynamodb):
        """Test case 2d: Lambda returns 400 error when date is missing."""
        event = {
            'productName': 'Test Product',
            'productId': 'PROD-001',
            'salesPrice': 99.99,
            'salesperson': 'John Doe'
        }
        context = {}
        
        result = index.lambda_handler(event, context)
        
        self.assertEqual(result['statusCode'], 400)
        body = json.loads(result['body'])
        self.assertIn('error', body)
        self.assertIn('Missing required field: date', body['error'])
    
    @patch.dict(os.environ, {'DYNAMODB_TABLE': 'test-products-table'})
    @patch('index.dynamodb')
    def test_returns_400_when_salesperson_missing(self, mock_dynamodb):
        """Test case 2e: Lambda returns 400 error when salesperson is missing."""
        event = {
            'productName': 'Test Product',
            'productId': 'PROD-001',
            'salesPrice': 99.99,
            'date': '2024-01-15'
        }
        context = {}
        
        result = index.lambda_handler(event, context)
        
        self.assertEqual(result['statusCode'], 400)
        body = json.loads(result['body'])
        self.assertIn('error', body)
        self.assertIn('Missing required field: salesperson', body['error'])
    
    @patch.dict(os.environ, {'DYNAMODB_TABLE': 'test-products-table'})
    @patch('index.dynamodb')
    def test_successfully_saves_product_and_returns_200(self, mock_dynamodb):
        """Test case 3: Lambda successfully saves product and returns 200."""
        # Mock the DynamoDB table
        mock_table = MagicMock()
        mock_dynamodb.Table.return_value = mock_table
        
        event = {
            'productName': 'Test Product',
            'productId': 'PROD-001',
            'salesPrice': 99.99,
            'date': '2024-01-15',
            'salesperson': 'John Doe'
        }
        context = {}
        
        result = index.lambda_handler(event, context)
        
        # Verify the response
        self.assertEqual(result['statusCode'], 200)
        self.assertIn('headers', result)
        self.assertEqual(result['headers']['Content-Type'], 'application/json')
        
        body = json.loads(result['body'])
        self.assertIn('message', body)
        self.assertEqual(body['message'], 'Product saved successfully')
        self.assertIn('productId', body)
        self.assertEqual(body['productId'], 'PROD-001')
        
        # Verify that DynamoDB put_item was called
        mock_table.put_item.assert_called_once()
        call_args = mock_table.put_item.call_args
        item = call_args[1]['Item']
        
        self.assertEqual(item['productId'], 'PROD-001')
        self.assertEqual(item['productName'], 'Test Product')
        self.assertEqual(item['salesPrice'], '99.99')
        self.assertEqual(item['date'], '2024-01-15')
        self.assertEqual(item['salesperson'], 'John Doe')
        self.assertIn('timestamp', item)
    
    @patch.dict(os.environ, {'DYNAMODB_TABLE': 'test-products-table'})
    @patch('index.dynamodb')
    def test_handles_event_with_body_field(self, mock_dynamodb):
        """Test that Lambda handles events with 'body' field (API Gateway format)."""
        mock_table = MagicMock()
        mock_dynamodb.Table.return_value = mock_table
        
        event = {
            'body': json.dumps({
                'productName': 'Test Product',
                'productId': 'PROD-002',
                'salesPrice': 149.99,
                'date': '2024-01-16',
                'salesperson': 'Jane Smith'
            })
        }
        context = {}
        
        result = index.lambda_handler(event, context)
        
        self.assertEqual(result['statusCode'], 200)
        body = json.loads(result['body'])
        self.assertEqual(body['productId'], 'PROD-002')
    
    @patch.dict(os.environ, {'DYNAMODB_TABLE': 'test-products-table'})
    @patch('index.dynamodb')
    def test_handles_string_event(self, mock_dynamodb):
        """Test that Lambda handles string events (JSON string)."""
        mock_table = MagicMock()
        mock_dynamodb.Table.return_value = mock_table
        
        event = json.dumps({
            'productName': 'Test Product',
            'productId': 'PROD-003',
            'salesPrice': 199.99,
            'date': '2024-01-17',
            'salesperson': 'Bob Johnson'
        })
        context = {}
        
        result = index.lambda_handler(event, context)
        
        self.assertEqual(result['statusCode'], 200)
        body = json.loads(result['body'])
        self.assertEqual(body['productId'], 'PROD-003')


if __name__ == '__main__':
    unittest.main()
