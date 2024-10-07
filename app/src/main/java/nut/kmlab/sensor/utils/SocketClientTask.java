package nut.kmlab.sensor.utils;

import android.util.Log;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.io.InputStream;
import java.nio.ByteBuffer;


public class SocketClientTask {
    private String serverAddress;
    private int serverPort;
    private String messageToSend = new String("hi");
    private ExecutorService executorService;
    private PrintWriter writer;
    private OutputStream outputStream;
    private Socket socket;

    // 构造函数，传递服务器地址、端口和消息
    public SocketClientTask(String address, int port) {
        this.serverAddress = address;
        this.serverPort = port;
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

                Log.i("SocketClientTask", "Socket connected to server.");

            } catch (Exception e) {
                Log.e("SocketClientTask","Init Socket Client Failed");
            }
        });
    }


    // 通过Socket发送数据
    public void sendData(float[][] data) {

        executorService.submit(() -> {  // 确保网络操作在后台线程中
        try {
            Log.i("SocketClientTask", "Data Submitted.");

            if (socket == null || outputStream == null) {
                Log.i("SocketClientTask", "Socket is not connected.");
                return;
            }


            // 将float[]转换为字节并发送
            byte[] byteData = floatArrayToBytes(data);

            outputStream.write(byteData);

            outputStream.flush();
            Log.i("SocketClientTask", "Data sent to server.");
        } catch (Exception e) {
            Log.e("Socket", "???");
        }});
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
    public void shutdown() {
        if (!executorService.isShutdown()) {
            executorService.shutdown();
        }
    }
}
