package rmiClient;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import rmiService.ParkingService;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;

public class BridgeServer {

    private static ParkingService parking;

    public static void startBridge() {
        try {
            // --- Connexion RMI ---
            Registry registry = LocateRegistry.getRegistry("localhost", 1099);
            parking = (ParkingService) registry.lookup("ParkingService");
            System.out.println("Client RMI connecté au serveur.");

            // --- Serveur HTTP ---
            HttpServer server = HttpServer.create(new InetSocketAddress(9000), 0);
            server.createContext("/api", new ApiHandler());
            server.setExecutor(null);
            server.start();

            System.out.println("Bridge REST démarré sur le port 9000");

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // ================= HANDLER API =====================
    static class ApiHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {

            URI requestURI = exchange.getRequestURI();
            String query = requestURI.getQuery();
            String response = "";

            try {
                if (query == null) {
                    response = "Missing parameters";
                } else if (query.contains("action=free")) {
                    response = String.valueOf(parking.placesLibres());
                } else if (query.contains("action=enter")) {
                    int place = parking.entrerVoiture();
                    response = String.valueOf(place);
                } else if (query.contains("action=exit")) {
                    int place = extractPlace(query);
                    boolean ok = parking.sortirVoiture(place);
                    response = ok ? "OK" : "ERROR";
                } else {
                    response = "Invalid action";
                }
            } catch (Exception e) {
                response = "ERROR: " + e.getMessage();
            }

            // Send response
            exchange.sendResponseHeaders(200, response.getBytes().length);
            OutputStream os = exchange.getResponseBody();
            os.write(response.getBytes());
            os.close();
        }

        private int extractPlace(String query) {
            // query = "action=exit&place=3"
            String[] parts = query.split("&");
            for (String p : parts) {
                if (p.startsWith("place=")) {
                    return Integer.parseInt(p.substring(6));
                }
            }
            return -1;
        }
    }

    // ======================================================

    public static void main(String[] args) {
        startBridge();
    }
}

