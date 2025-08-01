import javax.swing.*;
import javax.swing.Timer;
import java.awt.*;
import java.awt.event.*;
import java.util.*;
import java.io.*;

public class SnakeGame extends JPanel  {
    final int TILE_SIZE = 20;
    final int WIDTH = 40;
    final int HEIGHT = 40;
    LinkedList<Point> snake;
    Point food;
    int dirX = 1, dirY = 0;
    Timer timer;
    int score = 0;
    final int FOOD_LIMIT = 10; //시간초 최대시간
    int time=0; //지난시간
    long lastEatTime = 0;
    long lastPauseTime = 0;
    long startTime = 0;
    int secLeft=10;
    enum GameState {
        READY,
        RUNNING,
        PAUSED,
        GAME_OVER(""),
        CLEAR ("게임종료");
        String str;
        GameState (){}
        GameState (String str){
            this.str=str;
        }
    }

    String playerName;
    Color snakeColor;
    ArrayList<Record> ranking = new ArrayList<>();
    GameState gameState = GameState.RUNNING;
    static class Record {
        String name;
        int score;
        Record(String name, int score) {
            this.name = name;
            this.score = score;
        }
    }
    class KeyHandler extends KeyAdapter{
        @Override
        public void keyPressed(KeyEvent e) {
            int key = e.getKeyCode();

            if (e.getKeyCode() == KeyEvent.VK_ESCAPE) {
                repaint();
                if (gameState== GameState.RUNNING) {

                    timer.stop();
                    lastPauseTime = System.currentTimeMillis() - startTime;
                    System.out.println("-일시정지-");
                    gameState=GameState.PAUSED;
                } else {
                    startTime = System.currentTimeMillis() - lastPauseTime;
                    timer.start();
                    System.out.println("게임 재개!");
                    gameState=GameState.RUNNING;

                }
            }
            if (gameState!= GameState.RUNNING && key == KeyEvent.VK_SPACE) {
                initGame();
                repaint();
                gameState=GameState.RUNNING;
                return;
            }
            if (gameState== GameState.RUNNING) {
                if (key == KeyEvent.VK_LEFT && dirX != 1)  { dirX = -1; dirY = 0; }
                if (key == KeyEvent.VK_RIGHT && dirX != -1) { dirX = 1; dirY = 0; }
                if (key == KeyEvent.VK_UP && dirY != 1)   { dirX = 0; dirY = -1; }
                if (key == KeyEvent.VK_DOWN && dirY != -1) { dirX = 0; dirY = 1; }
            }
        }
    }
    class TimerHandler implements ActionListener{

        @Override
        public void actionPerformed(ActionEvent e) {
            if (gameState==GameState.GAME_OVER) {
                timer.stop();
                return;
            }
            time++;

            //int secPassed = (int)((System.currentTimeMillis() - lastEatTime) / 1000);
            if (time >= (FOOD_LIMIT*10) && gameState== GameState.RUNNING) {
                updateRanking();
                repaint();
                gameState=GameState.GAME_OVER;
                timer.stop();
                return;
            }

            move();
            repaint();
        }
    }



    public SnakeGame() {
        setPreferredSize(new Dimension(WIDTH * TILE_SIZE, HEIGHT * TILE_SIZE));
        setBackground(Color.BLACK);
        setFocusable(true);
        addKeyListener(new KeyHandler());
        playerName = JOptionPane.showInputDialog(this, "닉네임을 입력하세요:");
        if (playerName == null || playerName.isBlank()) playerName = "플레이어";
        snakeColor = JColorChooser.showDialog(this, "뱀 색상 고르기", Color.GREEN);
        if (snakeColor == null) snakeColor = Color.GREEN;
        loadRanking();
        initGame();
        this.timer = new Timer(100, new TimerHandler());
        long elapsedTime = System.currentTimeMillis() - startTime;
        timer.start();
    }

    void initGame() {
        snake = new LinkedList<>();
        snake.add(new Point(WIDTH / 2, HEIGHT / 2));
        dirX = 1;
        dirY = 0;
        score = 0;
        time=0;
        gameState = GameState.RUNNING;
        placeFood();
        //lastEatTime = System.currentTimeMillis();
        if (timer != null && !timer.isRunning()) {
            timer.start();
        }
    }

    void placeFood() {
        Random rand = new Random();
        while (true) {
            int x = rand.nextInt(WIDTH);
            int y = rand.nextInt(HEIGHT);
            Point temp = new Point(x, y);
            if (!snake.contains(temp)) {
                food = temp;
                break;
            }
        }
        //lastEatTime = System.currentTimeMillis();
    }

    void loadRanking() {
        ranking.clear();
        try (BufferedReader br = new BufferedReader(new FileReader("scores.txt"))) {
            String line;
            while ((line = br.readLine()) != null) {
                String[] parts = line.trim().split(",");
                if (parts.length == 2)
                    ranking.add(new Record(parts[0], Integer.parseInt(parts[1])));
            }
        } catch (Exception e) {}
    }

    void saveRanking() {
        try (PrintWriter pw = new PrintWriter(new FileWriter("scores.txt"))) {
            for (int i = 0; i < Math.min(5, ranking.size()); i++) {
                pw.println(ranking.get(i).name + "," + ranking.get(i).score);
            }
        } catch (Exception e) {}
    }

    void updateRanking() {
        ranking.add(new Record(playerName, score));
        ranking.sort((a, b) -> b.score - a.score);
        if (ranking.size() > 5) ranking.subList(5, ranking.size()).clear();
        saveRanking();
    }
    void move() {
        Point head = new Point(snake.getFirst().x + dirX, snake.getFirst().y + dirY);

        if (head.x < 0 || head.y < 0 || head.x >= WIDTH || head.y >= HEIGHT || snake.contains(head)) {
            gameState=GameState.GAME_OVER;
            updateRanking();
            return;
        }
        snake.addFirst(head);

        if (head.equals(food)) {
            score++;
            placeFood();
            time=0;

        } else {
            snake.removeLast();
        }
    }
    @Override
    public void paintComponent(Graphics g) {
        super.paintComponent(g);

        g.setColor(snakeColor);
        for (Point p : snake) {
            g.fillArc(p.x * TILE_SIZE, p.y * TILE_SIZE, TILE_SIZE, TILE_SIZE,0,360);
        }

        g.setColor(Color.RED);
        g.fillRect(food.x * TILE_SIZE, food.y * TILE_SIZE, TILE_SIZE, TILE_SIZE);

        g.setColor(Color.WHITE);
        g.setFont(new Font("굴림", Font.BOLD, 18));
        g.drawString("점수 : " + score, 10, 25);

        //int secLeft = FOOD_LIMIT - (int)((System.currentTimeMillis() - lastEatTime) / 1000);
         secLeft=(FOOD_LIMIT-time/10 );

        if (gameState==GameState.PAUSED) {                               //esc눌렀을때 폰트 나오도록 하려갛는데 여기선 나오지 않음 esc 누를때로가보자
            System.out.println("-게임중지상태-");
            g.setFont(new Font("굴림", Font.BOLD, 40));
            g.setColor(Color.WHITE);
            g.drawString("<일시정지>", 330, 520);
            g.setFont(new Font("굴림", Font.ITALIC, 40));
            g.drawString("-press esc to resume-", 200, 580);
        }

        if (gameState==GameState.RUNNING) {
            g.drawString("남은 시간 : " + secLeft + "초", 140, 25);
        }

        if (gameState==GameState.GAME_OVER) {
            g.setFont(new Font("굴림", Font.BOLD, 40));
            g.setColor(Color.WHITE);
            g.drawString("Game Over!", 100, 220);

            if (secLeft <= 0) {
                g.setFont(new Font("굴림", Font.BOLD, 24));
                g.drawString("타임 오버!", 140, 280);
            }

            g.setFont(new Font("굴림", Font.PLAIN, 18));
            g.setColor(Color.YELLOW);
            g.drawString("스페이스바를 누르면 다시 시작!", 90, 340);

            g.setColor(Color.CYAN);
            g.setFont(new Font("굴림", Font.BOLD, 22));
            g.drawString("랭킹 TOP 5", 100, 380);
            g.setFont(new Font("굴림", Font.PLAIN, 20));
            int y = 410;
            for (int i = 0; i < ranking.size(); i++) {
                g.drawString((i + 1) + "위: " + ranking.get(i).name + " - " + ranking.get(i).score + "점", 100, y);
                y += 28;
            }
        }
    }

    public static void main(String[] args) {
        JFrame frame = new JFrame("Snake Game");
        SnakeGame gamePanel = new SnakeGame();
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setContentPane(gamePanel);
        frame.pack();
        frame.setResizable(false);
        frame.setVisible(true);
    }
}
