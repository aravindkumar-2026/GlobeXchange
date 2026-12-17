
import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpExchange;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.Executors;
import java.util.regex.*;

public class CurrencyServer {

    public static void main(String[] args) throws Exception {

        int port = Integer.parseInt(
            System.getenv().getOrDefault("PORT", "8080")
        );

        HttpServer server = HttpServer.create(
            new InetSocketAddress("0.0.0.0", port), 0
        );

        server.createContext("/convert", CurrencyServer::convert);

        server.setExecutor(Executors.newCachedThreadPool());
        server.start();

        System.out.println("Currency Server started!");
        System.out.println("Server running on port " + port);
    }

    public static void convert(HttpExchange exchange)
            throws IOException {

        exchange.getResponseHeaders().set(
            "Access-Control-Allow-Origin", "*"
        );

        exchange.getResponseHeaders().set(
            "Access-Control-Allow-Methods", "GET, OPTIONS"
        );

        exchange.getResponseHeaders().set(
            "Access-Control-Allow-Headers", "Content-Type"
        );

        exchange.getResponseHeaders().set(
            "Content-Type", "application/json"
        );

        if (exchange.getRequestMethod().equals("OPTIONS")) {
            exchange.sendResponseHeaders(204, -1);
            return;
        }

        try {
            String query = exchange.getRequestURI().getQuery();

            String amountText = getValue(query, "amount");
            String from = getValue(query, "from");
            String to = getValue(query, "to");

            double amount = Double.parseDouble(amountText);

            if (!Double.isFinite(amount) || amount <= 0) {
                throw new Exception("Enter a valid amount");
            }

            String apiUrl =
                "https://open.er-api.com/v6/latest/" + from;

            URL url = new URL(apiUrl);

            HttpURLConnection connection =
                (HttpURLConnection) url.openConnection();

            connection.setRequestMethod("GET");
            connection.setConnectTimeout(10000);
            connection.setReadTimeout(10000);

            BufferedReader reader = new BufferedReader(
                new InputStreamReader(
                    connection.getInputStream()
                )
            );

            StringBuilder response = new StringBuilder();
            String line;

            while ((line = reader.readLine()) != null) {
                response.append(line);
            }

            reader.close();
            connection.disconnect();

            Pattern pattern = Pattern.compile(
                "\"" + Pattern.quote(to) + "\"\\s*:\\s*([0-9.]+)"
            );

            Matcher matcher = pattern.matcher(response.toString());

            if (!matcher.find()) {
                throw new Exception("Currency not found");
            }

            double rate = Double.parseDouble(matcher.group(1));
            double result = amount * rate;

            String json = String.format(
                java.util.Locale.US,
                "{\"success\":true,\"result\":%.4f,\"rate\":%.6f}",
                result, rate
            );

            sendResponse(exchange, 200, json);

        } catch (Exception e) {

            String message = e.getMessage() == null
                ? "Conversion failed"
                : e.getMessage().replace("\"", "'");

            sendResponse(
                exchange,
                400,
                "{\"success\":false,\"error\":\"" + message + "\"}"
            );
        }
    }

    private static String getValue(String query, String key)
            throws Exception {

        if (query == null) {
            throw new Exception("Missing parameters");
        }

        for (String part : query.split("&")) {
            String[] pair = part.split("=", 2);

            if (pair.length == 2 && pair[0].equals(key)) {
                return URLDecoder.decode(
                    pair[1], StandardCharsets.UTF_8.name()
                );
            }
        }

        throw new Exception("Missing parameter: " + key);
    }

    private static void sendResponse(
            HttpExchange exchange, int status, String response)
            throws IOException {

        byte[] data = response.getBytes(StandardCharsets.UTF_8);

        exchange.sendResponseHeaders(status, data.length);

        OutputStream output = exchange.getResponseBody();
        output.write(data);
        output.close();
    }
}
