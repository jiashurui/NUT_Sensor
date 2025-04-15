package nut.kmlab.sensor.utils;

import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.util.Log;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import nut.kmlab.sensor.constant.LabelMap;
import nut.kmlab.sensor.entity.SensorData;

public class SensorDataQueue {
    private static final int MAX_QUEUE_SIZE = 1000; // 缓存容量足够大以避免丢数据
    private static final int BATCH_SIZE = 20;       // 每次发送20条

    private final BlockingQueue<SensorData> sensorDataQueue = new LinkedBlockingQueue<>(MAX_QUEUE_SIZE);

    private float[] accelerometerData = new float[3];
    private float[] gyroscopeData = new float[3];
    private float[] magneticFieldData = new float[3];

    private long accelerometerTimestamp;
    private long gyroscopeTimestamp;
    private long magneticFieldTimestamp;
    private static final long TIME_THRESHOLD = 50000000L; // 50ms

    private String server = "10.0.0.11";
    private final int serverPort = 8081;

    private SocketClientTask client;
    private final ScheduledExecutorService sendingExecutor;
    private final TextView view;  // 用于更新预测结果文本

    public SensorDataQueue(String serverIP, TextView view) {
        this.server = serverIP;
        this.view = view;
        this.client = new SocketClientTask(server, serverPort);

        // 每500ms定时检查并发送数据
        sendingExecutor = Executors.newSingleThreadScheduledExecutor();
        sendingExecutor.scheduleWithFixedDelay(this::sendIfReady, 0, 500, TimeUnit.MILLISECONDS);
    }

    public void setServerIP(String serverIP) {
        this.server = serverIP;

        if (client != null) {
            client.closeConnection();
        }

        client = new SocketClientTask(server, serverPort);
    }

    public void onSensorChanged(SensorEvent event) {
        switch (event.sensor.getType()) {
            case Sensor.TYPE_ACCELEROMETER:
                accelerometerData = event.values.clone();
                accelerometerTimestamp = event.timestamp;
                break;

            case Sensor.TYPE_GYROSCOPE:
                gyroscopeData = event.values.clone();
                gyroscopeTimestamp = event.timestamp;
                break;

            case Sensor.TYPE_MAGNETIC_FIELD:
                magneticFieldData = event.values.clone();
                magneticFieldTimestamp = event.timestamp;
                break;
        }

        if (isDataAligned()) {
            boolean ok = sensorDataQueue.offer(
                    new SensorData(accelerometerData, gyroscopeData, magneticFieldData, accelerometerTimestamp));
            if (!ok) {
                Log.e("JavaError", "put data to queue failed");
            }
        }
    }

    private boolean isDataAligned() {
        long accGyroDiff = Math.abs(accelerometerTimestamp - gyroscopeTimestamp);
        long accMagDiff = Math.abs(accelerometerTimestamp - magneticFieldTimestamp);
        return accGyroDiff <= TIME_THRESHOLD && accMagDiff <= TIME_THRESHOLD;
    }

    private void sendIfReady() {
        try {
            if (sensorDataQueue.size() >= BATCH_SIZE) {
                List<SensorData> batch = new ArrayList<>();
                for (int i = 0; i < BATCH_SIZE; i++) {
                    SensorData d = sensorDataQueue.poll();
                    if (d != null) batch.add(d);
                }

                if (!batch.isEmpty()) {
                    float[][] dataToSend = convert(batch);
                    client.sendData(dataToSend);

                    Float result = client.getModelPredictResult();
                    if (result != null) {
                        view.post(() -> view.setText(LabelMap.getLabelName(result.intValue())));
                    }
                }
            }
        } catch (Exception e) {
            Log.e("Sender", "Send failed: " + e.getMessage());
        }
    }

    private float[][] convert(List<SensorData> list) {
        float[][] result = new float[list.size()][9];
        for (int i = 0; i < list.size(); i++) {
            SensorData d = list.get(i);
            result[i][0] = d.getAcc_x();
            result[i][1] = d.getAcc_y();
            result[i][2] = d.getAcc_z();
            result[i][3] = d.getGyo_x();
            result[i][4] = d.getGyo_y();
            result[i][5] = d.getGyo_z();
            result[i][6] = d.getMag_x();
            result[i][7] = d.getMag_y();
            result[i][8] = d.getMag_z();
        }
        return result;
    }

    public boolean isEmpty() {
        return sensorDataQueue.isEmpty();
    }

    public void flushRemaining() {
        List<SensorData> list = new ArrayList<>(sensorDataQueue);
        if (list.isEmpty()) return;
        try {
            float[][] data = convert(list);
            client.sendData(data);
            sensorDataQueue.clear();
        } catch (Exception e) {
            Log.e("SensorDataQueue", "flushRemaining error: " + e.getMessage());
        }
    }
    public int getQueueSize(){
        return sensorDataQueue.size();
    }
}