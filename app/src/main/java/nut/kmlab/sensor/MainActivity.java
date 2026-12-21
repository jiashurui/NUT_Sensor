package nut.kmlab.sensor;


import android.annotation.SuppressLint;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import android.content.Context;
import androidx.core.app.ActivityCompat;
import android.Manifest;
import android.content.pm.PackageManager;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import nut.kmlab.sensor.utils.SensorDataQueue;


public class MainActivity extends AppCompatActivity implements SensorEventListener {
    private SensorManager sensorManager;
    private TextView accelerationView;
    private TextView magneticFieldView;
    private TextView gyroscopeView;

    // 模型预测的值
    private TextView predictVal;
    private LocationManager locationManager;
    private LocationListener locationListener;
    private TextView locationView;
    private static final int LOCATION_PERMISSION_REQUEST_CODE = 1;
    private final static int SIMPLE_RATE = 100000; // time in us (100ms/10hz)

    private EditText serverIpInput;
    private Button startButton;
    private Button stopButton;
    private int sendingSession;
    private SensorDataQueue sensorDataQueue;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // 画面表示エリア
        accelerationView = findViewById(R.id.accelerationView);
        magneticFieldView = findViewById(R.id.magneticFieldView);
        gyroscopeView = findViewById(R.id.gyroscopeView);
        locationView = findViewById(R.id.locationView);
        predictVal = findViewById(R.id.modelPredict);
        serverIpInput = findViewById(R.id.ipaddress);
        serverIpInput.setText(R.string.server_ip);
        startButton = findViewById(R.id.button);
        stopButton = findViewById(R.id.stop);
        startButton.setOnClickListener(view -> startSending());
        stopButton.setOnClickListener(view -> stopSending());
        updateSendingControls(false);
        predictVal.setText(R.string.sending_idle);

        // センサManager
        sensorManager = (SensorManager) getSystemService(SENSOR_SERVICE);

        // GPS
        locationManager = (LocationManager) getSystemService(Context.LOCATION_SERVICE);

        // register GPS Listener
        locationListener = new LocationListener() {
            @SuppressLint("SetTextI18n")
            @Override
            public void onLocationChanged(@NonNull Location location) {
                // 处理新的位置更新
                double latitude = location.getLatitude();
                double longitude = location.getLongitude();
                double altitude = location.getAltitude();
                float accuracy = location.getAccuracy();

                // 显示位置信息
                locationView.setText("緯度: " + latitude  + "\n" +
                                     "経度: " + longitude + "\n" +
                                     "高度: " + altitude  + "\n" +
                                     "精度: " + accuracy);
            }

            @Override
            public void onFlushComplete(int requestCode) {
                LocationListener.super.onFlushComplete(requestCode);
            }
        };

        // 检查权限
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED && ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, LOCATION_PERMISSION_REQUEST_CODE);
        }
    }

    private void startSending() {
        if (sensorDataQueue != null) {
            return;
        }

        String serverIp = serverIpInput.getText().toString().trim();
        if (serverIp.isEmpty()) {
            serverIpInput.setError(getString(R.string.server_ip_required));
            serverIpInput.requestFocus();
            return;
        }

        // 回调可能来自旧连接，用会话编号避免影响后来新建的连接。
        int session = ++sendingSession;
        sensorDataQueue = new SensorDataQueue(serverIp,
                getResources().getInteger(R.integer.server_port),
                () -> runOnUiThread(() -> {
                    if (session == sendingSession && sensorDataQueue != null) {
                        stopSending();
                        Toast.makeText(this, R.string.server_connection_lost,
                                Toast.LENGTH_LONG).show();
                    }
                }));
        updateSendingControls(true);
        predictVal.setText(R.string.sending_waiting_prediction);
    }

    private void stopSending() {
        sendingSession++;
        if (sensorDataQueue != null) {
            sensorDataQueue.stopSending();
            sensorDataQueue = null;
        }
        updateSendingControls(false);
        predictVal.setText(R.string.sending_idle);
    }

    private void updateSendingControls(boolean sending) {
        startButton.setEnabled(!sending);
        stopButton.setEnabled(sending);
        serverIpInput.setEnabled(!sending);
    }

    @Override
    protected void onResume() {
        super.onResume();
        // 返回页面时恢复数值显示；发送仍需手动点击开始。
        Sensor accelerometerSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        Sensor gyroscopeSensor = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE);
        Sensor magneticSensor = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD);

        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                || ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000, 1, locationListener);
        }

        // 加速度センサ登録
        if (accelerometerSensor != null) {
            sensorManager.registerListener(this, accelerometerSensor, SIMPLE_RATE);
        } else {
            accelerationView.setText("加速度センサは使用できない");
        }

        // 磁気センサ登録
        if (magneticSensor != null) {
            sensorManager.registerListener(this, magneticSensor, SIMPLE_RATE);
        } else {
            magneticFieldView.setText("磁気センサは使用できない");
        }

        // 角速度センサ登録
        if (gyroscopeSensor != null) {
            sensorManager.registerListener(this, gyroscopeSensor, SIMPLE_RATE);
        } else {
            gyroscopeView.setText("角速度センサは使用できない");
        }
    }

    @SuppressLint("SetTextI18n")
    @Override
    public void onSensorChanged(SensorEvent event) {

        if (event.sensor.getType() == Sensor.TYPE_ACCELEROMETER) {
            //加速度値、重力含む
            float acc_x = event.values[0];
            float acc_y = event.values[1];
            float acc_z = event.values[2];
            accelerationView.setText("加速度\nX: " + acc_x + " m/s²\nY: " + acc_y + " m/s²\nZ: " + acc_z +" m/s²");
        }

        if (event.sensor.getType() == Sensor.TYPE_GYROSCOPE) {
            float gyo_x = event.values[0];
            float gyo_y = event.values[1];
            float gyo_z = event.values[2];
            gyroscopeView.setText("角速度\nX: " + gyo_x + " rad/s\nY: " + gyo_y + " rad/s\nZ: " + gyo_z + " rad/s");
        }

        if (event.sensor.getType() == Sensor.TYPE_MAGNETIC_FIELD) {
            float mag_x = event.values[0];
            float mag_y = event.values[1];
            float mag_z = event.values[2];

            // 显示磁场数据
            magneticFieldView.setText("磁気\nX: " + mag_x + " µT\nY: " + mag_y + " µT\nZ: " + mag_z + " µT");
        }


        // senor数值改变事件
        if (sensorDataQueue != null) {
            sensorDataQueue.onSensorChanged(event, predictVal);
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        //none
    }
    @Override
    protected void onPause() {
        super.onPause();
        stopSending();
        // 注销传感器监听器
        sensorManager.unregisterListener(this);

        // 位置の更新をストップ
        if (locationManager != null) {
            locationManager.removeUpdates(locationListener);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == LOCATION_PERMISSION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                    locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 0, 0, locationListener);
                }
            }
        }
    }



}
