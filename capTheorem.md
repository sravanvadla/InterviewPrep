CAP theorem

its stand for
-Consistency - all user see the same data at the same time
-Availability - every request get a response
-Partition tolerance- system workds despite network failures between nodes.

It is a fundamental principle in distributed systems that states that a distributed data store can only provide two out of the three guarantees at the same time.

-- in distributed system partition tolerance is a must, so we can only choose between consistency and availability.

NNetwork failure between nodes -
1. Stop serving data (consistence over availability)
2. wrong data (availability over consistency)

example of strong consistence
1. ticket booking platform (airline, events etc)
2. inventory system (ecommerce)
3. financial system (banking, stock trading)

example of availability over consistence
1. social media platform (facebook, twitter)
2. streaming platform (netflix, youtube)

example of partition tolerance over consistence and availability
1. DNS system (system that translates domain names to IP addresses)

For strong consistence
- implement distributed transaction management
- limit to single node
- accept higher latency
- ex-  postgresSQL
- RDBMS
- NoSQL with strong consistency node (DynamoDB)

For Strong Availability
- use multiple replicas
- - CDC and eventual consistency is ok
- ex - cassandra
