import json
import boto3
from datetime import datetime

dynamodb = boto3.resource('dynamodb')
table_name = None

def lambda_handler(event, context):
    global table_name
    
    # Get table name from environment variable
    import os
    table_name = os.environ.get('DYNAMODB_TABLE')
    
    if not table_name:
        return {
            'statusCode': 500,
            'body': json.dumps({'error': 'DynamoDB table name not configured'})
        }
    
    table = dynamodb.Table(table_name)
    
    try:
        # Parse input data
        if isinstance(event, str):
            data = json.loads(event)
        elif 'body' in event:
            data = json.loads(event['body']) if isinstance(event['body'], str) else event['body']
        else:
            data = event
        
        # Validate required fields
        required_fields = ['productName', 'productId', 'salesPrice', 'date', 'salesperson']
        for field in required_fields:
            if field not in data:
                return {
                    'statusCode': 400,
                    'body': json.dumps({'error': f'Missing required field: {field}'})
                }
        
        # Prepare item for DynamoDB
        item = {
            'productId': str(data['productId']),
            'date': data['date'],
            'productName': data['productName'],
            'salesPrice': str(data['salesPrice']),
            'salesperson': data['salesperson'],
            'timestamp': datetime.utcnow().isoformat()
        }
        
        # Put item in DynamoDB
        table.put_item(Item=item)
        
        return {
            'statusCode': 200,
            'headers': {
                'Content-Type': 'application/json'
            },
            'body': json.dumps({
                'message': 'Product saved successfully',
                'productId': item['productId']
            })
        }
        
    except Exception as e:
        print(f"Error: {str(e)}")
        return {
            'statusCode': 500,
            'body': json.dumps({'error': str(e)})
        }
