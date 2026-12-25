package com.github.gv2011.util.gpath.imp;

import java.util.List;

import oshi.ffm.SystemInfo;
import oshi.hardware.HWDiskStore;
import oshi.hardware.HWPartition;
import oshi.hardware.HardwareAbstractionLayer;

public class Main {
    public static void main(final String[] args) {
        // This instantiates the Foreign Function & Memory provider
        final SystemInfo si = new SystemInfo();
        final HardwareAbstractionLayer hal = si.getHardware();

        final List<HWDiskStore> diskStores = hal.getDiskStores();
        for (final HWDiskStore disk : diskStores) {
            if (disk.getSize() == 0) continue;

            System.out.println("Model:  " + disk.getModel());
            System.out.println("Serial: " + disk.getSerial());
            for(final HWPartition p :disk.getPartitions()){
              System.out.println("  UUID: " + p.getUuid());
              System.out.println("  Name: " + p.getName());
              System.out.println("  Mount Point: " + p.getMountPoint());
            }
        }
    }
}