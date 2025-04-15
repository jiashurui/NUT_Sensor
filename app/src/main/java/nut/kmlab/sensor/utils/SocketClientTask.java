package nut.kmlab.sensor.utils;

import android.util.Log;

import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.io.InputStream;
import java.util.Queue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;

public class SocketClientTask {
    private final String serverAddress;
    private final int serverPort;
    private final ExecutorService executorService;

    private PrintWriter writer;
    private OutputStream outputStream;
    private Socket socket;
    private boolean isRunning = false;

    // 缓存模型预测结果
    private final Queue<Float> model_out = new LinkedBlockingQueue<>(100);

    public SocketClientTask(String address, int port) {
        this.serverAddress = address;
        this.serverPort = port;
        this.executorService = Executors.newSingleThreadExecutor();

        connectSocket(); // 启动连接
    }

    // 异步连接 socket，并启动接收线程
    private void connectSocket() {
        executorService.submit(() -> {
            try {
                socket = new Socket(serverAddress, serverPort);
                outputStream = socket.getOutputStream();
                writer = new PrintWriter(outputStream, true);

                isRunning = true;
                Log.i("SocketClientTask", "Socket connected to server.");

                new Thread(this::receiveResponse).start(); // 启动接收服务端响应线程

            } catch (Exception e) {
                Log.e("SocketClientTask", "Init Socket Client Failed: " + e.getMessage());
            }
        });
    }

    // 异步发送 float[][] 数据
    public void sendData(float[][] data) {
        executorService.submit(() -> {
            try {
                if (socket == null || outputStream == null) {
                    Log.e("SocketClientTask", "Socket is not connected.");
                    return;
                }

                byte[] byteData = floatArrayToBytes(data);
                outputStream.write(byteData);
                outputStream.flush();

                Log.i("SocketClientTask", "Data sent to server.");
            } catch (Exception e) {
                Log.e("SocketClientTask", "Send failed: " + e.getMessage());
            }
        });
    }

    // 后台线程持续读取服务端 float 响应
    private void receiveResponse() {
        try {
            if (socket == null || !socket.isConnected()) {
                Log.e("SocketClientTask", "Socket is not connected or is null.");
                return;
            }

            InputStream inputStream = socket.getInputStream();
            byte[] responseBytes = new byte[4];

            while (isRunning) {
                int bytesRead = inputStream.read(responseBytes);
                if (bytesRead == -1) {
                    Log.i("SocketClientTask", "Server closed the connection.");
                    break;
                }

                if (bytesRead == 4) {
                    ByteBuffer buffer = ByteBuffer.wrap(responseBytes);
                    buffer.order(ByteOrder.BIG_ENDIAN); // 与服务端一致
                    float responseValue = buffer.getFloat();

                    model_out.offer(responseValue); // 加入预测值队列
                    Log.i("SocketClientTask", "Received: " + responseValue);
                }
            }

        } catch (IOException e) {
            Log.e("SocketClientTask", "Receive error: " + e.getMessage());
        } finally {
            closeConnection(); // 出错或结束时关闭
        }
    }

    // 外部调用，获取最新的预测结果（可能为 null）
    public Float getModelPredictResult() {
        return model_out.poll();
    }

    // 将 float[][] 转换为 byte[]
    private byte[] floatArrayToBytes(float[][] data) {
        int rows = data.length;
        int cols = data[0].length;

        ByteBuffer buffer = ByteBuffer.allocate(rows * cols * 4); // 每个 float 占 4 byte
        for (float[] row : data) {
            for (float val : row) {
                buffer.putFloat(val);
            }
        }
        return buffer.array();
    }

    // 关闭 socket 和资源
    public void closeConnection() {
        try {
            isRunning = false;

            if (socket != null && !socket.isClosed()) socket.close();
            if (outputStream != null) outputStream.close();
            if (!executorService.isShutdown()) executorService.shutdown();

        } catch (IOException e) {
            Log.e("SocketClientTask", "Close error: " + e.getMessage());
        }
    }
}