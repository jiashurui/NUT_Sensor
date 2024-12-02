package nut.kmlab.sensor.utils;

import android.util.Log;

import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.ByteOrder;
import java.util.Queue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;


public class SocketClientTask {
    private String serverAddress;
    private int serverPort;
    private static final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(1); // 线程池用于执行定时任务
    private static final long INTERVAL_MS = 2500; // 每2.5秒执行一次（单位：毫秒）

    private ExecutorService executorService;

    private PrintWriter writer;
    private OutputStream outputStream;
    private Socket socket;
    private boolean isRunning = false;  // 标记是否继续监听
    //model output
    private Queue<Float> model_out = new LinkedBlockingQueue<>(100);

    // 构造函数，传递服务器地址、端口和消息
    public SocketClientTask(String address, int port) {
        this.serverAddress = address;
        this.serverPort = port;
//        scheduler.scheduleWithFixedDelay(this::processAndSendData, 0, INTERVAL_MS, TimeUnit.MILLISECONDS);

        this.executorService = Executors.newSingleThreadExecutor();
        // 开启 Socket 通道
        new Thread(this::connectSocket).start();
    }

    // 连接到Socket服务器并保持连接
    private void connectSocket() {
        executorService.submit(() -> {
            try {
                // 创建Socket连接
                socket = new Socket(serverAddress, serverPort);
                outputStream = socket.getOutputStream();
                writer = new PrintWriter(outputStream, true);
                // 在连接成功后启动接收响应的线程
                // 启动一个线程来读取服务器的响应
                isRunning = true;
                // TODO 不接受服务器数据
                //new Thread(this::receiveResponse).start();
                Log.i("SocketClientTask", "Socket connected to server.");

            } catch (Exception e) {
                Log.e("SocketClientTask","Init Socket Client Failed");
            }
        });
    }


    // 通过Socket发送数据
    public void sendData(float[][] data) {

//        executorService.submit(() -> {  // 确保网络操作在后台线程中
        try {
            if (socket == null || outputStream == null) {
                Log.i("SocketClientTask", "Socket is not connected.");
                return;
            }

            Log.i("SocketClientTask", "Data Submitted.");
            // 将float[]转换为字节并发送
            byte[] byteData = floatArrayToBytes(data);

            outputStream.write(byteData);

            outputStream.flush();
            Log.i("SocketClientTask", "Data sent to server.");
        } catch (Exception e) {
            Log.e("Socket", "exception");
        }
//    });
    }

    // 持续接收来自服务器的响应
    private void receiveResponse() {
        try {
            if (socket == null || !socket.isConnected()) {
                Log.e("SocketClientTask", "Socket is not connected or is null.");
                return;
            }

            InputStream inputStream = socket.getInputStream();
            byte[] responseBytes = new byte[4];  // 服务器发送的是一个 float，占 4 个字节

            // 持续读取服务器的响应
            while (isRunning) {
                int bytesRead = inputStream.read(responseBytes);  // 读取字节流

                // 当 `bytesRead` 返回 -1 时，表示连接已关闭
                if (bytesRead == -1) {
                    Log.i("SocketClientTask", "Server has closed the connection.");
                    break;  // 退出循环，停止读取
                }

                if (bytesRead == 4) {
                    // 将字节数组转换为 float
                    ByteBuffer buffer = ByteBuffer.wrap(responseBytes);
                    buffer.order(ByteOrder.BIG_ENDIAN);  // 与服务器的字节序一致
                    float responseValue = buffer.getFloat();  // 解码 float 数据

                    // 往结果队列中写值
                    model_out.offer(responseValue);


                    Log.i("SocketClientTask", "Response from server: " + responseValue);
                } else {
                    Log.e("SocketClientTask", "Received unexpected number of bytes: " + bytesRead);
                }
            }
        } catch (IOException e) {
            Log.e("SocketClientTask", "Error receiving response from server: " + e.getMessage());
        } finally {
            closeConnection();  // 关闭连接和释放资源
        }
    }

    public Float getModelPredictResult(){
        return model_out.poll();
    }


    // 将 float[][] 转换为 byte[]
    private byte[] floatArrayToBytes(float[][] data) {
        int rows = data.length;
        int cols = data[0].length;

        // 每个 float 占 4 个字节，总共需要的字节数
        ByteBuffer buffer = ByteBuffer.allocate(rows * cols * 4);

        // 遍历二维数组并将每个 float 转换为字节并放入缓冲区
        for (int i = 0; i < rows; i++) {
            for (int j = 0; j < cols; j++) {
                buffer.putFloat(data[i][j]);
            }
        }

        return buffer.array();  // 返回字节数组
    }

    // 停止ExecutorService，防止内存泄漏
    public void closeConnection() {
        try {
            isRunning = false;  // 停止接收响应的循环

            if (socket != null && !socket.isClosed()) {

                socket.close();


            if (outputStream != null) {
                outputStream.close();
            }

            if (!executorService.isShutdown()) {
                executorService.shutdown();
            }
            }
        } catch (IOException e){
            Log.e("SocketClientTask", "error on closing server");
        }
    }
}
