import javax.swing.*;
import java.awt.*;
import java.util.Random;

public class ATCSimulation {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new MainFrame().setVisible(true));
    }
}

class MainFrame extends JFrame {
    private JButton startBtn, stopBtn;
    private JLabel radarStatusLabel, commStatusLabel;
    private JTextArea logArea;
    private volatile boolean running = false;

    private Service radarService, commService;
    private Thread simulationThread;
    private ChaosEngine chaos;

    public MainFrame() {
        setTitle("GACA ATC Service Simulation");
        setSize(600, 400);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        JPanel statusPanel = new JPanel(new GridLayout(2, 2));
        statusPanel.add(new JLabel("Radar Service:"));
        radarStatusLabel = new JLabel("OK");
        statusPanel.add(radarStatusLabel);
        statusPanel.add(new JLabel("Communication Service:"));
        commStatusLabel = new JLabel("OK");
        statusPanel.add(commStatusLabel);
        add(statusPanel, BorderLayout.NORTH);

        logArea = new JTextArea();
        logArea.setEditable(false);
        JScrollPane scrollPane = new JScrollPane(logArea);
        add(scrollPane, BorderLayout.CENTER);

        JPanel buttonsPanel = new JPanel();
        startBtn = new JButton("Start Simulation");
        stopBtn = new JButton("Stop Simulation");
        stopBtn.setEnabled(false);
        buttonsPanel.add(startBtn);
        buttonsPanel.add(stopBtn);
        add(buttonsPanel, BorderLayout.SOUTH);

        radarService = new Service("Radar", radarStatusLabel, logArea);
        commService = new Service("Communication", commStatusLabel, logArea);
        chaos = new ChaosEngine(radarService, commService, logArea);

        startBtn.addActionListener(e -> startSimulation());
        stopBtn.addActionListener(e -> stopSimulation());
    }

    private void startSimulation() {
        if (running)
            return;
        running = true;
        startBtn.setEnabled(false);
        stopBtn.setEnabled(true);

        radarService.startService();
        commService.startService();

        simulationThread = new Thread(() -> {
            Random random = new Random();
            while (running) {
                try {
                    Thread.sleep(8000);
                } catch (InterruptedException ignored) {
                }
                chaos.injectRandomChaos();
            }
        });
        simulationThread.start();

        logArea.append("Simulation started\n");
    }

    private void stopSimulation() {
        if (!running)
            return;
        running = false;
        startBtn.setEnabled(true);
        stopBtn.setEnabled(false);

        radarService.stopService();
        commService.stopService();
        logArea.append("Simulation stopped\n");
    }
}

class Service {
    private final String serviceName;
    private final JLabel statusLabel;
    private final JTextArea logArea;
    private volatile boolean running = false;

    public Service(String name, JLabel statusLabel, JTextArea logArea) {
        this.serviceName = name;
        this.statusLabel = statusLabel;
        this.logArea = logArea;
    }

    public void startService() {
        running = true;
        updateStatus("OK");
        logArea.append(serviceName + " service started\n");
    }

    public void stopService() {
        running = false;
        updateStatus("STOPPED");
        logArea.append(serviceName + " service stopped\n");
    }

    public void failService() {
        if (!running)
            return;
        updateStatus("FAIL");
        logArea.append(serviceName + " service FAILED\n");
        new Thread(() -> {
            try {
                Thread.sleep(5000);
            } catch (InterruptedException ignored) {
            } // recovery delay
            if (running) {
                recoverService();
            }
        }).start();
    }

    private void recoverService() {
        updateStatus("RECOVERING");
        logArea.append(serviceName + " service RECOVERING\n");
        try {
            Thread.sleep(3000);
        } catch (InterruptedException ignored) {
        }
        updateStatus("OK");
        logArea.append(serviceName + " service RECOVERED\n");
    }

    private void updateStatus(String status) {
        SwingUtilities.invokeLater(() -> statusLabel.setText(status));
    }

    public String getServiceName() {
        return serviceName;
    }
}

class ChaosEngine {
    private final Service[] services;
    private final JTextArea logArea;
    private final Random random = new Random();

    public ChaosEngine(Service s1, Service s2, JTextArea logArea) {
        this.services = new Service[] { s1, s2 };
        this.logArea = logArea;
    }

    public void injectRandomChaos() {
        int index = random.nextInt(services.length);
        if (random.nextBoolean()) {
            logArea.append("Chaos injected to " + services[index].getServiceName() + "\n");
            services[index].failService();
        }
    }
}