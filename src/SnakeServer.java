import java.io.*;
import java.net.*;
import java.awt.Point;
import java.util.*;

public class SnakeServer {
    static final int WIDTH = 30, HEIGHT = 30;
    static final int PORT = 9999;
    static final int TICK = 100;
    static Map<Integer, LinkedList<Point>> snakes = new HashMap<>();
    static Map<Integer, int[]> dirs = new HashMap<>();
    static Map<Integer, Integer> scores = new HashMap<>();
    static Map<Integer, Boolean> alive = new HashMap<>();
    static Point food = new Point(10, 10);
    static List<ClientHandler> clients = new ArrayList<>();
    static int playerIdSeq = 1;
    static List<Integer> rankings = new ArrayList<>();
    static Map<Integer, String> nicknames = new HashMap<>();
    static Map<Integer, int[]> colors = new HashMap<>();

    public static void main(String[] args) throws Exception {
        ServerSocket server = new ServerSocket(PORT);
        System.out.println("서버 시작!");
        new TimerThread().start();
        while (true) {
            Socket socket = server.accept();
            int id = playerIdSeq++;
            ClientHandler handler = new ClientHandler(socket, id);
            clients.add(handler);
            handler.start();
        }
    }

    static class TimerThread extends Thread {
        public void run() {
            while (true) {
                try { Thread.sleep(TICK); } catch (InterruptedException e) {}
                synchronized (snakes) {
                    for (int id : snakes.keySet()) {
                        if (alive.getOrDefault(id, false))
                            moveSnake(id);
                    }
                    broadcastState();
                }
            }
        }
    }

    static void moveSnake(int id) {
        LinkedList<Point> snake = snakes.get(id);
        int[] d = dirs.get(id);
        if (snake == null || d == null) return;
        Point head = new Point(snake.getFirst().x + d[0], snake.getFirst().y + d[1]);
        if (head.x < 0 || head.y < 0 || head.x >= WIDTH || head.y >= HEIGHT || snake.contains(head)) {
            alive.put(id, false);
            updateRanking(scores.getOrDefault(id, 0));
            return;
        }
        snake.addFirst(head);
        if (head.equals(food)) {
            scores.put(id, scores.get(id) + 1);
            placeFood();
        } else {
            snake.removeLast();
        }
    }

    static void updateRanking(int score) {
        rankings.add(score);
        rankings.sort(Comparator.reverseOrder());
        if (rankings.size() > 5) rankings = rankings.subList(0, 5);
    }

    static void placeFood() {
        Random rand = new Random();
        food = new Point(rand.nextInt(WIDTH), rand.nextInt(HEIGHT));
    }

    static void broadcastState() {
        StringBuilder sb = new StringBuilder();
        for (int id : snakes.keySet()) {
            sb.append(id).append(":");
            for (Point p : snakes.get(id)) {
                sb.append(p.x).append(",").append(p.y).append("|");
            }
            sb.append(";");
        }
        sb.append("FOOD:").append(food.x).append(",").append(food.y).append(";");
        for (int id : scores.keySet()) {
            sb.append("SCORE").append(id).append(":").append(scores.get(id)).append(";");
        }
        for (int id : alive.keySet()) {
            sb.append("ALIVE").append(id).append(":").append(alive.get(id) ? "1" : "0").append(";");
        }
        for (int id : snakes.keySet()) {
            sb.append("NAME").append(id).append(":").append(nicknames.getOrDefault(id, "플레이어")).append(";");
            int[] c = colors.getOrDefault(id, new int[]{0,255,0});
            sb.append("COLOR").append(id).append(":").append(c[0]).append(",").append(c[1]).append(",").append(c[2]).append(";");
        }
        sb.append("RANK:");
        for (int i = 0; i < rankings.size(); i++) {
            sb.append(rankings.get(i));
            if (i != rankings.size() - 1) sb.append(",");
        }
        sb.append(";");
        String msg = sb.toString();
        for (ClientHandler c : clients) {
            c.send(msg);
        }
    }

    static class ClientHandler extends Thread {
        Socket socket;
        PrintWriter out;
        int id;
        public ClientHandler(Socket socket, int id) {
            this.socket = socket;
            this.id = id;
            LinkedList<Point> mySnake = new LinkedList<>();
            mySnake.add(new Point(WIDTH / 2, HEIGHT / 2));
            synchronized (snakes) {
                snakes.put(id, mySnake);
                dirs.put(id, new int[]{1, 0});
                scores.put(id, 0);
                alive.put(id, true);
            }
        }
        public void send(String msg) {
            if (out != null) out.println(msg);
        }
        public void run() {
            try {
                out = new PrintWriter(socket.getOutputStream(), true);
                BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                out.println("ID:" + id);

                String nameLine = in.readLine();
                if (nameLine != null && nameLine.startsWith("NAME:")) {
                    nicknames.put(id, nameLine.substring(5));
                } else {
                    nicknames.put(id, "플레이어");
                }
                String colorLine = in.readLine();
                if (colorLine != null && colorLine.startsWith("COLOR:")) {
                    String[] rgb = colorLine.substring(6).split(",");
                    int[] arr = new int[3];
                    for (int i = 0; i < 3; i++) arr[i] = Integer.parseInt(rgb[i]);
                    colors.put(id, arr);
                } else {
                    colors.put(id, new int[]{0,255,0});
                }
                broadcastState();

                String line;
                while ((line = in.readLine()) != null) {
                    if (line.startsWith("DIR:")) {
                        String[] t = line.substring(4).split(",");
                        int dx = Integer.parseInt(t[0]);
                        int dy = Integer.parseInt(t[1]);
                        synchronized (dirs) {
                            dirs.put(id, new int[]{dx, dy});
                        }
                    } else if (line.equals("RESTART")) {
                        synchronized (snakes) {
                            LinkedList<Point> mySnake = new LinkedList<>();
                            mySnake.add(new Point(WIDTH / 2, HEIGHT / 2));
                            snakes.put(id, mySnake);
                            dirs.put(id, new int[]{1, 0});
                            scores.put(id, 0);
                            alive.put(id, true);
                        }
                    }
                }
            } catch (Exception e) {}
            finally {
                synchronized (snakes) {
                    snakes.remove(id);
                    dirs.remove(id);
                    scores.remove(id);
                    alive.remove(id);
                    nicknames.remove(id);
                    colors.remove(id);
                }
                clients.remove(this);
                try { socket.close(); } catch (IOException e) {}
            }
        }
    }
}
