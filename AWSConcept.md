## AWS Core Concepts

### 1) EC2 (Elastic Compute Cloud)

- EC2 is an AWS service that lets you launch and manage virtual servers called **instances** in the AWS Cloud.
- It provides secure, on-demand, and scalable compute capacity.
- You can add or remove servers in minutes and pay only for what you use.
- "Elastic" means you can scale compute capacity up or down based on demand.

### 2) IAM (Identity and Access Management)

- IAM is a web service that helps you securely control access to AWS resources.
- IAM controls:
    - **Authentication**: who can sign in.
    - **Authorization**: what permissions they have.
- **Important note**: when one AWS service needs to access another AWS service, required IAM permissions must be
  granted.
- This is usually done using:
    - IAM Role (recommended for AWS-hosted workloads)
    - IAM Policy (defines allowed actions on resources)
- Example:
    - EC2 service reading from S3 needs `s3:GetObject` permission.
    - Lambda writing logs to CloudWatch needs `logs:CreateLogGroup`, `logs:CreateLogStream`, and `logs:PutLogEvents`.

### 3) AMI (Amazon Machine Image)

- An AMI is a template that contains software configuration required to launch an EC2 instance.
- It can include:
    - Operating system
    - Application server
    - Applications
- You can use AWS-provided AMIs, community AMIs, or create your own custom AMI.

### 4) Key Pair

- A key pair is a set of security credentials used to connect to an EC2 instance.
- It consists of:
    - Public key (stored by AWS)
    - Private key file, usually `.pem` (stored by you)
- Together, they enable secure access to your instance.

### 5) How to Connect to EC2

- Use **SSH** to connect to the EC2 server.
- Use **HTTP/HTTPS** to access the application running on that server.

### 6) Security Group

- A Security Group is a virtual firewall for one or more EC2 instances.
- It supports **allow rules** (not explicit deny rules).
- Rules are based on protocol, port, and source/destination IP.
- You can allow access such as:
    - SSH (port 22) from My IP or a custom IP range
    - HTTP (port 80) or HTTPS (port 443) from required sources

---

## Basic EC2 Deployment Flow (Manual)

- Keep your application JAR and `.pem` key file ready.

### End-to-End Flow: Calling One AWS Service from Another (EC2 -> S3)

1. Create an EC2 instance.
2. Create an IAM role with required S3 permissions.
    - In your case, attach `AmazonS3FullAccess` (works for learning/demo).
    - For production, prefer least-privilege custom policy.
3. Attach that IAM role to the EC2 instance.
4. Connect to the EC2 instance using the `.pem` key.
5. Upload the JAR file to EC2 using `scp`.
6. Install required software (for example Java).
7. Run the JAR on EC2.

### 1. Upload JAR to EC2

```bash
scp -i "GetDateTime.pem" ./GetDateTime-1.0-SNAPSHOT.jar ec2-user@ec2-13-201-98-64.ap-south-1.compute.amazonaws.com:/home/ec2-user/
scp -i "springBootApp.pem" ./s3demo-0.0.1-SNAPSHOT.jar ec2-user@ec2-13-233-126-165.ap-south-1.compute.amazonaws.com:/home/ec2-user/

scp -i "dynamoDBKey.pem" ./s3demo-0.0.1-SNAPSHOT.jar ec2-user@ec2-15-206-146-226.ap-south-1.compute.amazonaws.com:/home/ec2-user/
```

### 2. Connect to EC2 (command available in AWS console)

```bash
ssh -i "s3demo.pem" ec2-user@ec2-13-201-98-64.ap-south-1.compute.amazonaws.com
```

### Prerequisite on EC2: Install Required Software (Like Local Setup)

- Before running the application, install required runtime/software on EC2 (for example, Java for a Spring Boot JAR).

```bash
sudo dnf update -y
sudo dnf install -y java-17-amazon-corretto
java -version
```

### 3. Run the application on EC2

- Run in background (optional):

```bash
nohup java -jar GetDateTime-1.0-SNAPSHOT.jar > app.log 2>&1 &
```

- Run `s3demo` with `dev` profile and custom output file name:

```bash
nohup java -jar s3demo-0.0.1-SNAPSHOT.jar --spring.profiles.active=dev >  output.log 2>&1 &
```

Check logs/process:

```bash
tail -f output.log
or 
cat output.log
```

### Important Note on Credentials

- If IAM role is attached to EC2, your application can access S3 without hardcoding access key/secret key values.
- If IAM role is not used, then access key, secret key, region, and bucket name must be configured in the application.

### Pointer: EC2 App Access to S3 and DynamoDB

- Your understanding is correct: to connect an EC2-deployed application with S3 and DynamoDB, create an IAM role for EC2
  and attach policies with only required permissions.
- Attach the role to the EC2 instance (or Auto Scaling Launch Template) so the app gets temporary credentials
  automatically.
- Avoid hardcoded access key/secret key in app config for AWS-hosted workloads.

Example least-privilege policy (adjust ARNs as needed):

```json
{
  "Version": "2012-10-17",
  "Statement": [
    {
      "Sid": "S3Access",
      "Effect": "Allow",
      "Action": [
        "s3:GetObject",
        "s3:PutObject",
        "s3:ListBucket"
      ],
      "Resource": [
        "arn:aws:s3:::your-bucket-name",
        "arn:aws:s3:::your-bucket-name/*"
      ]
    },
    {
      "Sid": "DynamoDBAccess",
      "Effect": "Allow",
      "Action": [
        "dynamodb:GetItem",
        "dynamodb:PutItem",
        "dynamodb:UpdateItem",
        "dynamodb:Query",
        "dynamodb:Scan"
      ],
      "Resource": "arn:aws:dynamodb:ap-south-1:123456789012:table/your-table-name"
    }
  ]
}
```

### ⚠️ Without IAM Role — S3 Operations Will Fail

- If no IAM role is attached to the EC2 instance and no credentials are configured, the application **cannot connect to
  or upload files to S3**.
- Any S3 operation (such as upload via POST/PUT) will throw an **Access Denied** or **credentials not found** error.
- Common error you will see:
    - `com.amazonaws.SdkClientException: Unable to load AWS credentials from any provider in the chain`
    - `AmazonS3Exception: Access Denied (Status Code: 403)`
- To fix this, either:
    - Attach an IAM role with S3 permissions to the EC2 instance (recommended), or
    - Provide access key and secret key in the application configuration.

- In real SDLC projects, deployment is usually done through a CI/CD pipeline instead of manual copy.

---

## S3 (Simple Storage Service)

- S3 is a highly scalable, durable, and secure object storage service.
- It is used to store and retrieve any amount of data from anywhere.
- Common use cases:
    - Backup
    - Archiving
    - Big data analytics
    - Disaster recovery
    - Content distribution

### 1) Bucket

- A bucket is the top-level container in S3 where objects are stored.
- Bucket names must be unique across all AWS accounts and regions.
- You can create a bucket in any AWS region.

### 2) Object

- An object is any file uploaded to an S3 bucket.
- Each object includes:
    - Data
    - Metadata
    - A unique identifier called a key

### 3) Key

- The key is the unique name/path of an object inside a bucket.

### 4) Region

- The AWS region where the bucket is created.
- Can two different region can have same name bucket ?
-
- No, bucket names must be globally unique across all AWS accounts and regions.
- How to store the data in different region from one application ?
-
- You can create buckets in different regions and configure your application to upload data to the desired bucket
-

### 5) Storage Classes

- S3 supports storage classes with different cost and access patterns, for example:
    - S3 Standard (frequently accessed)
    - S3 Intelligent-Tiering
    - Infrequent Access classes
    - Archival classes (for long-term retention)

### 6) Public Access Control

- Public access settings control who can access bucket/object data.
- Keep public access blocked unless there is a clear business need.

---

## Accessing S3

- You can access S3 using:
    - AWS Management Console
    - AWS CLI
    - AWS SDKs

### Typical Steps

1. Create a bucket with required name and region.
2. Configure bucket permissions.
3. From a service, provide required configuration:
    - Region
    - Bucket name
    - Credentials (access key and secret key) when applicable
4. Configure your service bean/client to perform operations:
    - Upload
    - Download
    - Delete
    - List objects

---

## S3 Access Using IAM User (as in your flow)

1. Create an IAM user.
2. Assign required permissions (directly or via group).
3. Generate access key and secret key for that IAM user.
4. Use region, bucket name, access key, and secret key in your service configuration.
5. Perform S3 operations (upload/download/delete/list) from the service.

## Recommended Production Practice

- For AWS-hosted services, prefer **IAM Roles** over long-term access keys.
- Follow least-privilege permissions.
- Use CI/CD for deployment in real projects.

## AWS DynamoDB (NoSQL)  (also MongoDB, Cassandra, etc.)

- class of DB that handdle unstructured data and can scale horizontally. It is a NoSQL database service provided by AWS.
  example - JSON data, key-value pairs, etc.
- its fully no sql manage by aws, its serverless, and can scale automatically.
- we do not need to create the instance like RDS in aws, we just need to create the table and start using it.
- we can store the using unique key and value pair, and we can query the data using the key.
- low latency, build in secirity, and high availability.
- Relal time data change tracking
- inmemory caching
- auto expire old data- TTL
- integrated with IAM
- on demand backup and restore
- secondly indexes for faster query - GSI/LSI

-So first create the table , mention the partition key (primary key)

- go with default setting for the free tier, and then start using it.

## AWS Lambda

- AWS Lambda is a **serverless compute service** where AWS manages the servers for you.
- You upload the **code** (or a deployment package), and Lambda runs that code when an event or request arrives.
- It can be used with multiple supported runtimes/languages such as **Java, Python, Node.js, C#, Go**, and others
  supported by AWS.
- Lambda automatically **scales based on incoming requests or events**.
- It is a **pay-per-use** service:
    - You are billed for the **execution time** and number of requests.
    - You are **not charged for idle time** when the function is not running.
- It is best suited for **intermittent, event-driven, or low-to-moderate traffic** workloads.
- Common use cases:
    - API backends
    - File processing
    - Scheduled jobs
    - Event processing from S3, DynamoDB, SQS, SNS, or EventBridge

### Lambda Execution Flow

1. A request/event triggers the Lambda function.
2. AWS starts the function execution environment.
3. Your code runs for that request/event.
4. The function completes and the environment may be reused or removed.

### Important Notes

- You do **not** provision or manage servers manually.
- You only upload the application code and its dependencies.
- Lambda is a strong fit when requests are not continuous or when you want automatic scaling without server management.

### Lambda Limitations / Pointers

- **Cold start latency**: the first request after inactivity can be slower because AWS may need to initialize the
  execution environment.
- **Maximum execution time**: one Lambda invocation can run for a maximum of **15 minutes**.
- **Resource limits**:
    - Memory is configurable only within AWS Lambda limits.
    - Temporary storage (`/tmp`) is limited compared to a full server.
    - It is not ideal for very large, long-running, or heavy compute workloads.
- **Debugging can be harder** than local or always-running applications because execution is short-lived and depends
  more on logs, metrics, and tracing.
- **Tighter coupling with AWS services**: Lambda is often used with S3, DynamoDB, API Gateway, SQS, SNS, and
  EventBridge, so designs can become more AWS-specific.
- Because of these limits, Lambda is usually best for **event-driven, short-running, stateless workloads**.

Interview Question

- S3 is public or private by default? if its public how to fix it?
- By default, S3 buckets and objects are private. However, if you configure bucket policies or ACLs to allow public
  access, they can become public. To fix it, you can:
    - Block public access at the bucket level using the S3 console or AWS CLI.
    - Review and remove any public bucket policies or ACLs.

-- API Gateway is a fully managed service that lets you create, publish, maintain, and monitor APIs at scale. It can handle thousands of concurrent API
 calls and helps you manage traffic, authorization, and monitoring. It supports RESTful APIs, WebSocket APIs, and HTTP APIs.
