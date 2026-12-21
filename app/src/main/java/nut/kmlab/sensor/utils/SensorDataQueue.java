package nut.kmlab.sensor.utils;

import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.util.Log;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.ArrayList;
import java.util.List;

import nut.kmlab.sensor.entity.SensorData;

public class SensorDataQueue {
    private static final int MAX_QUEUE_SIZE = 20;
    private long lastSentTimestamp = 0;
    private static final long MIN_TIME_BETWEEN_SENDS = 2000; // 最小发送间隔：2秒
    private boolean sending = true;

    private boolean accUpdated;

    private boolean gyroUpdated;

    private boolean magUpdated;

    private final BlockingQueue<SensorData> sensorDataQueue = new LinkedBlockingQueue<>(MAX_QUEUE_SIZE);

    public SensorDataQueue(String serverIP, int serverPort, Runnable onConnectionClosed) {
        this.client = new SocketClientTask(serverIP, serverPort, onConnectionClosed);
    }

    private final SocketClientTask client;

    public void stopSending() {
        sending = false;
        sensorDataQueue.clear();
        accUpdated = false;
        gyroUpdated = false;
        magUpdated = false;
        lastSentTimestamp = 0;
        client.closeConnection();
    }
    // 传感器数据的缓存
    private float[] accelerometerData = new float[3];
    private float[] gyroscopeData = new float[3];
    private float[] magneticFieldData = new float[3];

    // 时间戳
    private long accelerometerTimestamp;
    private long gyroscopeTimestamp;
    private long magneticFieldTimestamp;

    // 时间阈值
    private static final long TIME_THRESHOLD = 100000000L; // 100ms


    // 方法用于处理传感器更新
    public void onSensorChanged(SensorEvent event) {
        if (!sending) {
            return;
        }

        switch (event.sensor.getType()) {
            case Sensor.TYPE_ACCELEROMETER:
                accelerometerData = event.values.clone();
                accelerometerTimestamp = event.timestamp;
                accUpdated = true;
                break;

            case Sensor.TYPE_GYROSCOPE:
                gyroscopeData = event.values.clone();
                gyroscopeTimestamp = event.timestamp;
                gyroUpdated = true;
                break;

            case Sensor.TYPE_MAGNETIC_FIELD:
                magneticFieldData = event.values.clone();
                magneticFieldTimestamp = event.timestamp;
                magUpdated = true;
                break;
        }

        if (accUpdated && gyroUpdated && magUpdated && isDataAligned()) {
            // 创建一个新的传感器数据包并加入队列
            SensorData packet = new SensorData(accelerometerData, gyroscopeData, magneticFieldData, accelerometerTimestamp);
            boolean ok = sensorDataQueue.offer(packet);

            if(!ok){
                Log.e("JavaError", "put data to queue failed");
            }


            accUpdated = false;

            gyroUpdated = false;

            magUpdated = false;
            
            long currentTime = System.currentTimeMillis();

            // 当队列满 MAX_QUEUE_SIZE 个数据时，将数据发送至服务器并清空队列。
            if (sensorDataQueue.size() == MAX_QUEUE_SIZE &&  (currentTime - lastSentTimestamp) >= MIN_TIME_BETWEEN_SENDS) {

                //传送数据给服务端
                sendDataToServer();
                sensorDataQueue.clear();
                lastSentTimestamp = currentTime;
            }
        }
    }

    // 检查传感器数据是否对齐
    private boolean isDataAligned() {
        long accGyroDiff = Math.abs(accelerometerTimestamp - gyroscopeTimestamp);
        long accMagDiff = Math.abs(accelerometerTimestamp - magneticFieldTimestamp);
        return accGyroDiff <= TIME_THRESHOLD && accMagDiff <= TIME_THRESHOLD;
    }

    // 将缓存的传感器数据发送至服务器。
    private void sendDataToServer() {
        List<SensorData> dataToSend = new ArrayList<>(sensorDataQueue); // 复制队列内容
        try {
            client.sendData(convert(dataToSend));
        } catch (Exception e) {
            Log.e("SensorDataQueue", "Error submitting sensor data to server.", e);
        }
    }

    private float[][] convert(List<SensorData> sensorDataList){
        // 获取列表的大小，行数为数据的大小，列数为每个SensorData对象中的属性个数 (12 个属性)
        int rows = sensorDataList.size();
        int cols = 9;  // acc_x, acc_y, acc_z, gyo_x, gyo_y, gyo_z, mag_x, mag_y, mag_z,

        // 创建一个二维数组来存储所有 SensorData 对象的数据
        float[][] result = new float[rows][cols];


        // 遍历列表，将每个 SensorData 对象的数据放入二维数组中
        for (int i = 0; i < rows; i++) {
            SensorData sensorData = sensorDataList.get(i);

            // 按顺序将 SensorData 对象中的值放入二维数组中
            result[i][0] = sensorData.getAcc_x();
            result[i][1] = sensorData.getAcc_y();
            result[i][2] = sensorData.getAcc_z();
            result[i][3] = sensorData.getGyo_x();
            result[i][4] = sensorData.getGyo_y();
            result[i][5] = sensorData.getGyo_z();
            result[i][6] = sensorData.getMag_x();
            result[i][7] = sensorData.getMag_y();
            result[i][8] = sensorData.getMag_z();
        }
        return result;
    }
}
