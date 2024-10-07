# app/src/main/python/my_script.py

def say_hello(name):
    return f"Hello, {name} from Python!"


def process_sensor_data(sensor_data_list):
    def process_sensor_data(sensor_data_list):
        for data in sensor_data_list:
            # 处理每个 SensorDataPacket
            acc_data = data['accelerometerData']
            gyro_data = data['gyroscopeData']
            mag_data = data['magneticFieldData']
            timestamp = data['timestamp']

            print(f"Timestamp: {timestamp}, Acc: {acc_data}, Gyro: {gyro_data}, Mag: {mag_data}")

