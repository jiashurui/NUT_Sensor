package nut.kmlab.sensor.utils;

import android.util.Log;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.util.Queue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.atomic.AtomicBoolean;

public class SocketClientTask {
    private static final int CONNECT_TIMEOUT_MS = 5000;
    private final String serverAddress;
    private final int serverPort;
    private final Runnable onConnectionClosed;
    private final ExecutorService executorService = Executors.newSingleThreadExecutor();
    // 提前创建 Socket，使停止操作也能取消尚未完成的连接。
    private final Socket socket = new Socket();
    private final AtomicBoolean closed = new AtomicBoolean(false);
    private final Queue<Float> modelOutput = new LinkedBlockingQueue<>(100);
    private OutputStream outputStream;

    public SocketClientTask(String address, int port, Runnable onConnectionClosed) {
        this.serverAddress = address;
        this.serverPort = port;
        this.onConnectionClosed = onConnectionClosed;
        executorService.execute(this::connectSocket);
    }

    private void connectSocket() {
        try {
            if (closed.get()) {
                return;
            }
            socket.connect(new InetSocketAddress(serverAddress, serverPort), CONNECT_TIMEOUT_MS);
            outputStream = socket.getOutputStream();
            if (!closed.get()) {
                Log.i("SocketClientTask", "Socket connected to server.");
                new Thread(this::receiveResponse, "sensor-response").start();
            }
        } catch (IOException | IllegalArgumentException e) {
            handleConnectionFailure(e);
        }
    }

    // 与连接操作共用单线程执行器，连接完成后才发送，避免阻塞主线程。
    public void sendData(float[][] data) {
        if (closed.get()) {
            return;
        }
        byte[] byteData = floatArrayToBytes(data);
        try {
            executorService.execute(() -> {
                if (closed.get()) {
                    return;
                }
                try {
                    outputStream.write(byteData);
                    outputStream.flush();
                    Log.i("SocketClientTask", "Data sent to server.");
                } catch (IOException e) {
                    handleConnectionFailure(e);
                }
            });
        } catch (RejectedExecutionException e) {
            // 停止与提交任务同时发生时，丢弃该批数据。
            if (!closed.get()) {
                throw e;
            }
        }
    }

    private void receiveResponse() {
        try {
            DataInputStream inputStream = new DataInputStream(socket.getInputStream());
            while (!closed.get()) {
                // readFloat 会读满4字节，支持 TCP 将一次响应分成多段到达。
                float response = inputStream.readFloat();
                if (!closed.get()) {
                    modelOutput.offer(response);
                }
            }
        } catch (IOException e) {
            handleConnectionFailure(e);
        }
    }

    public Float getModelPredictResult() {
        return modelOutput.poll();
    }

    private byte[] floatArrayToBytes(float[][] data) {
        int rows = data.length;
        int cols = data[0].length;
        ByteBuffer buffer = ByteBuffer.allocate(rows * cols * Float.BYTES);
        for (float[] row : data) {
            for (float value : row) {
                buffer.putFloat(value);
            }
        }
        return buffer.array();
    }

    private void handleConnectionFailure(Exception error) {
        if (!closed.get()) {
            Log.e("SocketClientTask", "Socket connection failed or closed.", error);
        }
        closeConnection(true);
    }

    public void closeConnection() {
        closeConnection(false);
    }

    private void closeConnection(boolean notify) {
        if (!closed.compareAndSet(false, true)) {
            return;
        }
        try {
            // 同时中断正在连接、发送或接收的操作。
            socket.close();
        } catch (IOException e) {
            Log.e("SocketClientTask", "Error closing socket.", e);
        } finally {
            executorService.shutdownNow();
            modelOutput.clear();
        }
        if (notify && onConnectionClosed != null) {
            onConnectionClosed.run();
        }
    }
}
