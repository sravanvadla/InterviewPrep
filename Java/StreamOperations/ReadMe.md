
Future is useful for representing an asynchronous result, but its API is relatively limited for building asynchronous workflows.

CompletableFuture extends Future and also implements CompletionStage, allowing dependent actions and asynchronous pipelines to be composed.


Future
   |
   +-- "Here is your result."
   |
   +-- get()
   |
   +-- blocks if result isn't ready


CompletableFuture -- We can use chain operations-- More exception Handling-- Most suitable for building asynchronous workflows
   |
   +-- "When result is ready, do this."
   |
   +-- thenApply()
   +-- thenCompose()
   +-- thenCombine()
   +-- exceptionally()
   +-- handle() 
   +-- allOf()
   +-- anyOf()
   
   ===
   
   
   Method	Think of it as
supplyAsync()	Start async task that returns a value
runAsync()	Start async task with no result
thenApply()	Transform result
thenAccept()	Consume result
thenRun()	Run something after completion
thenCompose()	Chain another async operation
thenCombine()	Combine two independent results
allOf()	Wait for all
anyOf()	First completed
exceptionally()	Recover from failure
handle()	Handle success + failure
whenComplete()	Observe completion
join()	Wait without checked exceptions
get()	Wait with Future semantics
complete()	Manually complete a future
completeExceptionally()	Manually fail a future
