package eecs1021;

import org.firmata4j.firmata.FirmataDevice;
import org.firmata4j.ssd1306.SSD1306;
import org.firmata4j.I2CDevice;
import java.io.IOException;
import org.firmata4j.Pin;
import edu.princeton.cs.introcs.StdDraw;
import java.util.ArrayList;


public class FinalProject {

    private static final double MAX_VOLTAGE = 3.6;
    private static int watered = 0;
    private static final byte OLED_I2C_ADDRESS = 0x3C; // OLED Display

    private static int timerCounter = 0;

    private static ArrayList<Integer> timePointcounter = new ArrayList<>(); //clo3
    private static ArrayList<Double> moistureValueslist = new ArrayList<>();




    public static void main(String[] args) {
        FirmataDevice board = new FirmataDevice("/dev/cu.usbserial-0001" );
        try {
            board.start();
            board.ensureInitializationIsDone();

            I2CDevice i2cOLED = board.getI2CDevice(OLED_I2C_ADDRESS);
            SSD1306 OLEDdisplay = new SSD1306(i2cOLED, SSD1306.Size.SSD1306_128_64);
            OLEDdisplay.init();

            Pin moisturelvlPin = board.getPin(Pins.A1);
            Pin pumpwtrPin = board.getPin(Pins.D2);


            runMonitoringLoop(moisturelvlPin, pumpwtrPin, OLEDdisplay);

        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            try {
                board.stop();

            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    private static void runMonitoringLoop(Pin moisturelvlPin, Pin pumpwtrPin, SSD1306 OLEDdisplay) throws InterruptedException, IOException {
        while (true) {

            double moistureRawValue = moisturelvlPin.getValue();
            double referenceVoltage = 5.0;
            double maxAnalogValue = 1023.0;

            double moistureVoltage = (moistureRawValue / maxAnalogValue) * referenceVoltage;
            System.out.println(moistureVoltage);
            double moisturePercent = calcMoisturePercent(moistureVoltage); // clo1
            System.out.println("soil moisture is: " + moisturePercent + "%");

            updateDisplay(OLEDdisplay, moisturePercent);
            cntrlPump(pumpwtrPin, moisturePercent);
            createGraph(moistureVoltage);

            Thread.sleep(5000);
        }
    }

    private static double calcMoisturePercent(double moistureVoltage) {
        double percent = 100 * (1 - (moistureVoltage - 2.55));
        return Math.max(0, Math.min(percent, 100));
    }

    private static void cntrlPump(Pin pumpwtrPin, double moisturePercent) throws IOException { //clo4
        try {
            if (moisturePercent < 18.0) {
                pumpwtrPin.setValue(1);

                watered++;
                System.out.println("watering");
                if (watered >= 2.0) {
                    pumpwtrPin.setValue(0);
                    watered = 0;
                }
            } else {
                pumpwtrPin.setValue(0);
            }
        } catch (Exception e) {
            e.printStackTrace();
            pumpwtrPin.setValue(0);
        }
    }

    private static void updateDisplay(SSD1306 OLEDdisplay, double moisturePercent) { //clo5
        OLEDdisplay.clear();
        String moistureText = ("Moisture:" + moisturePercent + "%");
        String pumpControlText = "";
        if (moisturePercent < 20.0) {
            pumpControlText = "Pumping Water: ON";
        } else {
            pumpControlText = "Pumping Water: OFF";
        }
        OLEDdisplay.getCanvas().drawString(0, 0, moistureText);
        OLEDdisplay.getCanvas().drawString(0, 10, pumpControlText);
        OLEDdisplay.display();
    }

    public static void createGraph(double moistureVoltage) { //clo2
        timePointcounter.add(timerCounter);
        moistureValueslist.add(moistureVoltage);

        int xScaleStart = Math.max(0, timerCounter - 10 + 1);
        int xScaleEnd = xScaleStart + 10;

        StdDraw.setXscale(xScaleStart, xScaleEnd);
        StdDraw.setYscale(0, 5);
        StdDraw.clear();

        StdDraw.setPenRadius(0.005);
        StdDraw.setPenColor(StdDraw.BLACK);

        StdDraw.line(xScaleStart, 0, xScaleEnd, 0);
        StdDraw.line(xScaleStart, 0, xScaleStart, 5);
        StdDraw.text(xScaleStart + 5, -0.15, "Time (s)");
        StdDraw.text(xScaleStart - 0.2, 2.5, "Voltage (V)", 90);
        StdDraw.text(xScaleStart+0.25, 5.05, "5 Volts");
        StdDraw.text(xScaleStart+0.25, -0.15, "0 Volts");

        StdDraw.setPenRadius(0.01);
        StdDraw.setPenColor(StdDraw.RED);

        for (int i = 1; i < timePointcounter.size(); i++) {
            if (timePointcounter.get(i) >= xScaleStart) {
                StdDraw.line(timePointcounter.get(i - 1), moistureValueslist.get(i - 1), timePointcounter.get(i), moistureValueslist.get(i));
            }
        }

        timerCounter++;
    }

}
