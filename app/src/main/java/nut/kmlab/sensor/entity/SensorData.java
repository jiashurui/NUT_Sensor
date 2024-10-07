package nut.kmlab.sensor.entity;

public class SensorData {
    private float acc_x;
    private float acc_y;
    private float acc_z;
    private float gyo_x;
    private float gyo_y;
    private float gyo_z;
    private float mag_x;
    private float mag_y;
    private float mag_z;
    private float gps_x;
    private float gps_y;
    private float gps_z;

    public SensorData(float[] accelerometerData, float[] gyroscopeData, float[] magneticFieldData, long accelerometerTimestamp) {
        this.acc_x = accelerometerData[0];
        this.acc_y = accelerometerData[1];
        this.acc_z = accelerometerData[2];

        this.gyo_x = gyroscopeData[0];
        this.gyo_y = gyroscopeData[1];
        this.gyo_z = gyroscopeData[2];

        this.mag_x = magneticFieldData[0];
        this.mag_y = magneticFieldData[1];
        this.mag_z = magneticFieldData[2];
    }

    public float getAcc_x() {
        return acc_x;
    }

    public void setAcc_x(float acc_x) {
        this.acc_x = acc_x;
    }

    public float getAcc_y() {
        return acc_y;
    }

    public void setAcc_y(float acc_y) {
        this.acc_y = acc_y;
    }

    public float getAcc_z() {
        return acc_z;
    }

    public void setAcc_z(float acc_z) {
        this.acc_z = acc_z;
    }

    public float getGyo_x() {
        return gyo_x;
    }

    public void setGyo_x(float gyo_x) {
        this.gyo_x = gyo_x;
    }

    public float getGyo_y() {
        return gyo_y;
    }

    public void setGyo_y(float gyo_y) {
        this.gyo_y = gyo_y;
    }

    public float getGyo_z() {
        return gyo_z;
    }

    public void setGyo_z(float gyo_z) {
        this.gyo_z = gyo_z;
    }

    public float getMag_x() {
        return mag_x;
    }

    public void setMag_x(float mag_x) {
        this.mag_x = mag_x;
    }

    public float getMag_y() {
        return mag_y;
    }

    public void setMag_y(float mag_y) {
        this.mag_y = mag_y;
    }

    public float getMag_z() {
        return mag_z;
    }

    public void setMag_z(float mag_z) {
        this.mag_z = mag_z;
    }

    public float getGps_x() {
        return gps_x;
    }

    public void setGps_x(float gps_x) {
        this.gps_x = gps_x;
    }

    public float getGps_y() {
        return gps_y;
    }

    public void setGps_y(float gps_y) {
        this.gps_y = gps_y;
    }

    public float getGps_z() {
        return gps_z;
    }

    public void setGps_z(float gps_z) {
        this.gps_z = gps_z;
    }

}
