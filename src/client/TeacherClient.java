package client;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

/**
 * Interactive TCP console client for lecturers to submit grades and query GPA rankings.
 */
public class TeacherClient {

    public static void main(String[] args) {
        String host = (args.length >= 1) ? args[0] : "localhost";
        int port = 8888;
        if (args.length >= 2) {
            try {
                port = Integer.parseInt(args[1]);
            } catch (NumberFormatException e) {
                System.err.println("Invalid port, using default 8888.");
            }
        }

        try (Socket socket = new Socket(host, port);
             BufferedReader in = new BufferedReader(
                     new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
             PrintWriter out = new PrintWriter(
                     new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
             Scanner scanner = new Scanner(System.in, StandardCharsets.UTF_8)) {

            System.out.println("May chu: " + in.readLine());

            while (true) {
                System.out.print("\nNhap lenh (NHAP / THEM / XEM / TOP / STATS / CSV / HELP / EXIT): ");
                if (!scanner.hasNextLine()) {
                    break;
                }
                String cmd = scanner.nextLine().trim();
                if (cmd.isEmpty()) {
                    continue;
                }
                if (cmd.equalsIgnoreCase("EXIT") || cmd.equalsIgnoreCase("QUIT")) {
                    break;
                }

                out.println(cmd);

                String response;
                while ((response = in.readLine()) != null) {
                    if ("EOF".equals(response)) {
                        break;
                    }
                    System.out.println("-> " + response);
                }
            }
        } catch (IOException e) {
            System.err.println("Khong the ket noi den may chu: " + e.getMessage());
        }
    }
}
