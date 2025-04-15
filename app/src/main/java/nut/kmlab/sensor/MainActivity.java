package nut.kmlab.sensor;


import android.annotation.SuppressLint;
import android.content.Intent;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.content.Context;
import androidx.core.app.ActivityCompat;
import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Handler;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import android.widget.Toast;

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

    private String serverIp = "10.0.0.11";

    // 画面输入IP地址,动态修改IP相关参数(避免输入一位就触发改一次IP地址)
    private Handler ipUpdateHandler = new Handler();
    private Runnable ipUpdateRunnable;
    private static final long IP_UPDATE_DELAY = 1000; // 延迟时间：1000ms（1秒）

    private SensorDataQueue sensorDataQueue = new SensorDataQueue(serverIp);
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // ボタン押すーー＞画面遷移
        Button button = findViewById(R.id.button);
        button.setOnClickListener(v -> {
            Intent intent = new Intent();
            intent.setClass(MainActivity.this, MainActivity2.class);
            startActivity(intent);
        });
        // 画面表示エリア
        accelerationView = findViewById(R.id.accelerationView);
        magneticFieldView = findViewById(R.id.magneticFieldView);
        gyroscopeView = findViewById(R.id.gyroscopeView);
        locationView = findViewById(R.id.locationView);
        predictVal = findViewById(R.id.modelPredict);
        // IP文本框
        EditText editText = findViewById(R.id.ipaddress);
        String defaultIp = serverIp;
        editText.setText(defaultIp);

        // IP 修改按钮
        Button ipConfirmBtn = findViewById(R.id.ipconfirm);
        ipConfirmBtn.setOnClickListener(v -> {
            String inputIp = editText.getText().toString().trim();

            if (!inputIp.isEmpty() && isValidIP(inputIp)) {
                serverIp = inputIp;
                sensorDataQueue.setServerIP(serverIp);

                // 弹出提示
                Toast.makeText(MainActivity.this, "已切换至新 IP: " + serverIp, Toast.LENGTH_SHORT).show();

                // 清除焦点并收起键盘
                clearEditTextFocus(editText);
            } else {
                Toast.makeText(MainActivity.this, "请输入有效的 IPv4 地址", Toast.LENGTH_SHORT).show();
            }
        });

        //设置服务端的IP
        sensorDataQueue.setServerIP(serverIp);
        // センサManager
        sensorManager = (SensorManager) getSystemService(SENSOR_SERVICE);

        // 加速度センサ
        Sensor accelerometerSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);

        // 角速度センサ
        Sensor gyroscopeSensor = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE);

        // 磁気センサ
        Sensor magneticSensor = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD);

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
        } else {
            // 请求位置更新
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
        sensorDataQueue.onSensorChanged(event ,predictVal);
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        //none
    }
    @Override
    protected void onPause() {
        super.onPause();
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

    private void clearEditTextFocus(EditText editText) {
        editText.clearFocus();
        InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) {
            imm.hideSoftInputFromWindow(editText.getWindowToken(), 0);
        }
    }

    private boolean isValidIP(String ip) {
        String ipRegex =
                "^((25[0-5]|2[0-4]\\d|1\\d{2}|[1-9]?\\d)\\.){3}" +
                        "(25[0-5]|2[0-4]\\d|1\\d{2}|[1-9]?\\d)$";
        return ip.matches(ipRegex);
    }

}