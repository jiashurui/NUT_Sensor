package nut.kmlab.sensor;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Handler;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import nut.kmlab.sensor.utils.SensorDataQueue;

public class MainActivity extends AppCompatActivity implements SensorEventListener {
    private SensorManager sensorManager;
    private TextView accelerationView;
    private TextView magneticFieldView;
    private TextView gyroscopeView;
    private TextView predictVal;
    private TextView locationView;
    private TextView queueStatusView;
    private final Handler queueHandler = new Handler();

    private LocationManager locationManager;
    private LocationListener locationListener;

    private static final int LOCATION_PERMISSION_REQUEST_CODE = 1;
    private static final int SIMPLE_RATE = 100000; // 100ms = 10Hz

    private String serverIp = "10.0.0.11";
    private SensorDataQueue sensorDataQueue;

    private void clearEditTextFocus(EditText editText) {
        editText.clearFocus();
        InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) {
            imm.hideSoftInputFromWindow(editText.getWindowToken(), 0);
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // UI 控件绑定
        accelerationView = findViewById(R.id.accelerationView);
        magneticFieldView = findViewById(R.id.magneticFieldView);
        gyroscopeView = findViewById(R.id.gyroscopeView);
        locationView = findViewById(R.id.locationView);
        predictVal = findViewById(R.id.modelPredict);
        queueStatusView = findViewById(R.id.queueStatus);

        EditText editText = findViewById(R.id.ipaddress);
        Button ipConfirmBtn = findViewById(R.id.ipconfirm);
        editText.setText(serverIp);

        ipConfirmBtn.setOnClickListener(v -> {
            String inputIp = editText.getText().toString().trim();
            if (!inputIp.isEmpty()) {
                serverIp = inputIp;
                sensorDataQueue.setServerIP(serverIp);
                Toast.makeText(MainActivity.this, "已切换至新 IP: " + serverIp, Toast.LENGTH_SHORT).show();
                clearEditTextFocus(editText);
            } else {
                Toast.makeText(MainActivity.this, "请输入有效的 IP 地址", Toast.LENGTH_SHORT).show();
            }
        });

        // 初始化数据队列工具
        sensorDataQueue = new SensorDataQueue(serverIp, predictVal);

        // 注册传感器
        sensorManager = (SensorManager) getSystemService(SENSOR_SERVICE);
        Sensor accelerometerSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        Sensor gyroscopeSensor = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE);
        Sensor magneticSensor = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD);

        if (accelerometerSensor != null) {
            sensorManager.registerListener(this, accelerometerSensor, SIMPLE_RATE);
        }
        if (gyroscopeSensor != null) {
            sensorManager.registerListener(this, gyroscopeSensor, SIMPLE_RATE);
        }
        if (magneticSensor != null) {
            sensorManager.registerListener(this, magneticSensor, SIMPLE_RATE);
        }

        // GPS 设置
        locationManager = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        locationListener = new LocationListener() {
            @SuppressLint("SetTextI18n")
            @Override
            public void onLocationChanged(@NonNull Location location) {
                locationView.setText("緯度: " + location.getLatitude() + "\n" +
                        "経度: " + location.getLongitude() + "\n" +
                        "高度: " + location.getAltitude() + "\n" +
                        "精度: " + location.getAccuracy());
            }
        };
        // 队列积压情况
        // 每秒更新一次队列长度
        queueHandler.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (sensorDataQueue != null) {
                    int size = sensorDataQueue.getQueueSize();  // 👈 新增这个方法
                    queueStatusView.setText("队列积压：" + size + " 条");
                }
                queueHandler.postDelayed(this, 1000); // 每 1 秒更新一次
            }
        }, 1000);

        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, LOCATION_PERMISSION_REQUEST_CODE);
        } else {
            locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000, 1, locationListener);
        }
    }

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
        sensorDataQueue.onSensorChanged(event);
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {}

    @Override
    protected void onPause() {
        super.onPause();
        sensorManager.unregisterListener(this);
        if (locationManager != null) {
            locationManager.removeUpdates(locationListener);
        }
        if (!sensorDataQueue.isEmpty()) {
            sensorDataQueue.flushRemaining();  // 保证最后剩下的数据也发出去
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == LOCATION_PERMISSION_REQUEST_CODE && grantResults.length > 0 &&
                grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 0, 0, locationListener);
            }
        }
    }
}