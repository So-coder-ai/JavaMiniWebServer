# JavaMiniWebServer

Lightweight HTTP web server using pure Java socket programming.

## Requirements covered

- Listens on port `8080`
- Handles HTTP `GET` requests
- Parses HTTP request headers
- Serves static files from `public/`
- Concurrent clients via **thread per connection**
- Returns HTTP status codes
- Logs requests to the terminal
- Serves `index.html` for `/`

## Project structure

- `src/Server.java`: accepts connections and spawns a thread per client
- `src/ClientHandler.java`: handles one client connection (request -> response)
- `src/HttpRequestParser.java`: reads/parses request line + headers
- `src/HttpResponseBuilder.java`: builds HTTP/1.1 responses
- `public/`: static files (e.g. `index.html`)

## Build and run (Windows PowerShell)

From the `JavaMiniWebServer` folder:

```powershell
mkdir out -Force | Out-Null
javac -d out src\*.java
java -cp out Server
```

Then open `http://localhost:8080/` in your browser.

## Example request

`GET /index.html`

Response starts with:

`HTTP/1.1 200 OK`

