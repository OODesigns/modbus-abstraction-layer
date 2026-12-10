package com.oodesigns.devicecomms.device.sensors.configuration;

import com.oodesigns.devicecomms.device.sensors.CarbonDioxideSensor;
import com.oodesigns.devicecomms.device.sensors.HumiditySensor;
import com.oodesigns.devicecomms.device.sensors.ParticulateMatterSensor;
import com.oodesigns.devicecomms.device.sensors.TemperatureSensor;
import com.oodesigns.devicecomms.device.sensors.input.AnalogInputChannelPort;
import com.oodesigns.devicecomms.device.sensors.profile.RoomSensorProfile;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class SensorComponentsConfiguration {
    @Bean
    public TemperatureSensor temperatureSensor(final AnalogInputChannelPort inputReader,
                                               final RoomSensorProfile profile) {
        return new TemperatureSensor(inputReader, profile.temperature());
    }

    @Bean
    public HumiditySensor humiditySensor(final AnalogInputChannelPort inputReader,
                                         final RoomSensorProfile profile) {
        return new HumiditySensor(inputReader, profile.humidity());
    }

    @Bean
    public ParticulateMatterSensor particulateMatterSensor(final AnalogInputChannelPort inputReader,
                                                           final RoomSensorProfile profile) {
        return new ParticulateMatterSensor(inputReader, profile.particulate(),
                profile.particulateRange(), profile.particulateSize());
    }

    @Bean
    public CarbonDioxideSensor carbonDioxideSensor(final AnalogInputChannelPort inputReader,
                                                   final RoomSensorProfile profile) {
        return new CarbonDioxideSensor(inputReader, profile.carbonDioxide(), profile.carbonDioxideRange());
    }
}