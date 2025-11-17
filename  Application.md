--- 
**register:**

`curl -s -X POST http://localhost:8080/api/register \
-H "Content-Type: application/json" \
-d '{"username":"admin","password":"admin123"}'
`
- you should replace your own choice of username and password to register a new account.
- this interface is permit to all brokers 

**login:**

``curl -s -X POST http://localhost:8080/api/login \        
-H "Content-Type: application/json" \
-d '{"username":"admin","password":"admin123"}'`
`
- the same, use your own account information you've got from the register process to access the application
- if making it to access the system, you will get a token, which is very useful. make sure to send other instructions with the token afterward if you want to access your own information, or you want to ask some questions.

**token:**
- regard of the legal duration of the token, it is under considering now.
- usually, we use the command below to store the token in the environment to make things easy:`export TOKEN = ...`

