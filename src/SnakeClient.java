import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.Point;
import java.io.*;
import java.net.*;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.Map;
import java.util.List;
import java.util.ArrayList;

public class SnakeClient extends JPanel implements KeyListener {
    final int TILE_SIZE = 20;
    final int WIDTH = 30, HEIGHT = 30;
    int myId = -1;
    boolean myAlive = true;

    Map<Integer, LinkedList<Point>> snakes = new HashMap<>();
    Map<Integer, Integer> scores = new HashMap<>();
    Map<Integer, Boolean> alive = new HashMap<>();
    Map<Integer, String> nicknames = new HashMap<>();
    Map<Integer, Color> colors = new HashMap<>();
    Point food = new Point(10, 10);
    List<Integer> rankings = new ArrayList<>();

    Socket socket;
    PrintWriter out;
    String myName;
    Color myColor;

    public SnakeClient() {
        setPreferredSize(new Dimension(WIDTH * TILE_SIZE, HEIGHT * TILE_SIZE + 110));
        setBackground(Color.BLACK);
        setFocusable(true);
        addKeyListener(this);
        myName = JOptionPane.showInputDialog(this, "닉네임을 입력하세요:");
        if (myName == null || myName.isBlank()) myName = "플레이어";
        myColor = JColorChooser.showDialog(this, "뱀 색상 고르기", Color.GREEN);
        if (myColor == null) myColor = Color.GREEN;
        try {
            socket = new Socket("192.168.0.39", 9999);
            out = new PrintWriter(socket.getOutputStream(), true);
            out.println("NAME:" + myName);
            out.println("COLOR:" + myColor.getRed() + "," + myColor.getGreen() + "," + myColor.getBlue());
            new Thread(() -> listen()).start();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "서버 연결 실패: " + e.getMessage());
            System.exit(0);
        }
    }

    void listen() {
        try {
            BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            String line;
            while ((line = in.readLine()) != null) {
                if (line.startsWith("ID:")) {
                    myId = Integer.parseInt(line.substring(3));
                } else {
                    parseGameState(line);
                    repaint();
                }
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "서버와 연결이 끊어졌습니다.");
            System.exit(0);
        }
    }

    void parseGameState(String msg) {
        snakes.clear();
        scores.clear();
        alive.clear();
        rankings.clear();
        nicknames.clear();
        colors.clear();
        for (String token : msg.split(";")) {
            if (token.isEmpty()) continue;
            if (token.startsWith("FOOD:")) {
                String[] t = token.substring(5).split(",");
                food = new Point(Integer.parseInt(t[0]), Integer.parseInt(t[1]));
            } else if (token.startsWith("SCORE")) {
                int idx = token.indexOf(":");
                int pid = Integer.parseInt(token.substring(5, idx));
                int sc = Integer.parseInt(token.substring(idx + 1));
                scores.put(pid, sc);
            } else if (token.startsWith("ALIVE")) {
                int idx = token.indexOf(":");
                int pid = Integer.parseInt(token.substring(5, idx));
                boolean isAlive = token.substring(idx + 1).equals("1");
                alive.put(pid, isAlive);
                if (pid == myId) myAlive = isAlive;
            } else if (token.startsWith("RANK:")) {
                String s = token.substring(5);
                if (!s.isEmpty()) {
                    for (String n : s.split(",")) {
                        rankings.add(Integer.parseInt(n));
                    }
                }
            } else if (token.startsWith("NAME")) {
                int idx = token.indexOf(":");
                int pid = Integer.parseInt(token.substring(4, idx));
                String name = token.substring(idx + 1);
                nicknames.put(pid, name);
            } else if (token.startsWith("COLOR")) {
                int idx = token.indexOf(":");
                int pid = Integer.parseInt(token.substring(5, idx));
                String[] rgb = token.substring(idx + 1).split(",");
                int r = Integer.parseInt(rgb[0]);
                int g = Integer.parseInt(rgb[1]);
                int b = Integer.parseInt(rgb[2]);
                colors.put(pid, new Color(r, g, b));
            } else if (token.contains(":")) {
                String[] t = token.split(":");
                int pid = Integer.parseInt(t[0]);
                LinkedList<Point> list = new LinkedList<>();
                for (String p : t[1].split("\\|")) {
                    if (p.isEmpty()) continue;
                    String[] xy = p.split(",");
                    list.add(new Point(Integer.parseInt(xy[0]), Integer.parseInt(xy[1])));
                }
                snakes.put(pid, list);
            }
        }
    }

    int getMyDirX() {
        LinkedList<Point> s = snakes.get(myId);
        if (s == null || s.size() < 2) return 0;
        return s.get(0).x - s.get(1).x;
    }
    int getMyDirY() {
        LinkedList<Point> s = snakes.get(myId);
        if (s == null || s.size() < 2) return 0;
        return s.get(0).y - s.get(1).y;
    }

    @Override
    public void keyPressed(KeyEvent e) {
        if (!myAlive) {
            if (e.getKeyCode() == KeyEvent.VK_SPACE) {
                out.println("RESTART");
            }
            return;
        }
        int dx = 0, dy = 0;
        if (e.getKeyCode() == KeyEvent.VK_LEFT  && getMyDirX() != 1)  { dx = -1; dy = 0; }
        if (e.getKeyCode() == KeyEvent.VK_RIGHT && getMyDirX() != -1) { dx = 1;  dy = 0; }
        if (e.getKeyCode() == KeyEvent.VK_UP    && getMyDirY() != 1)  { dx = 0;  dy = -1; }
        if (e.getKeyCode() == KeyEvent.VK_DOWN  && getMyDirY() != -1) { dx = 0;  dy = 1; }
        if (dx != 0 || dy != 0) {
            out.println("DIR:" + dx + "," + dy);
        }
    }
    public void keyTyped(KeyEvent e) {}
    public void keyReleased(KeyEvent e) {}

    @Override
    public void paintComponent(Graphics g) {
        super.paintComponent(g);
        g.setColor(Color.RED);
        g.fillRect(food.x * TILE_SIZE, food.y * TILE_SIZE, TILE_SIZE, TILE_SIZE);
        for (int id : snakes.keySet()) {
            Color c = colors.getOrDefault(id, id == myId ? Color.GREEN : Color.YELLOW);
            g.setColor(c);
            for (Point p : snakes.get(id)) {
                g.fillArc(p.x * TILE_SIZE, p.y * TILE_SIZE, TILE_SIZE, TILE_SIZE,0,360);
            }
        }
        g.setColor(Color.WHITE);
        int x = 10, y = HEIGHT * TILE_SIZE + 25;
        for (int id : scores.keySet()) {
            String n = nicknames.getOrDefault(id, id == myId ? "나" : "플레이어" + id);
            String label = n + ": " + scores.get(id);
            g.drawString(label, x, y);
            x += 160;
        }
        if (!myAlive) {
            g.setFont(new Font("굴림", Font.BOLD, 40));
            g.setColor(Color.RED);
            g.drawString("Game Over!", 80, 200);
            g.setFont(new Font("굴림", Font.PLAIN, 18));
            g.setColor(Color.YELLOW);
            g.drawString("스페이스바를 누르면 다시 시작!", 70, 320);

            g.setColor(Color.CYAN);
            g.setFont(new Font("굴림", Font.BOLD, 22));
            g.drawString("랭킹 TOP 5", 90, 370);
            g.setFont(new Font("굴림", Font.PLAIN, 20));
            int yy = 400;
            for (int i = 0; i < rankings.size(); i++) {
                g.drawString((i + 1) + "위: " + rankings.get(i) + "점", 90, yy);
                yy += 28;
            }
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(()-> {
            JFrame frame = new JFrame("멀티플레이 Snake Game");
            SnakeClient panel = new SnakeClient();
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setContentPane(panel);
            frame.pack();
            frame.setResizable(false);
            frame.setVisible(true);
        });
    }
}
