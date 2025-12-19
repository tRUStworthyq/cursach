package com.overlay;

import com.sun.jna.Native;
import com.sun.jna.platform.win32.GDI32;
import com.sun.jna.platform.win32.User32;
import com.sun.jna.platform.win32.WinDef.*;
import com.sun.jna.platform.win32.WinGDI;
import com.sun.jna.platform.win32.WinGDI.BITMAPINFO;
import com.sun.jna.platform.win32.WinNT.HANDLE;
import com.sun.jna.Memory;
import com.sun.jna.win32.StdCallLibrary;

import java.awt.Rectangle;
import java.awt.Robot;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;

public class ScreenCapture {

    private Robot robot;
    private BufferedImage cachedImage;
    private int[] cachedPixels;
    private int lastWidth = 0;
    private int lastHeight = 0;

    public ScreenCapture() {
        try {
            robot = new Robot();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public BufferedImage captureWindow(HWND hwnd) {
        RECT rect = new RECT();
        User32.INSTANCE.GetWindowRect(hwnd, rect);
        
        int width = rect.right - rect.left;
        int height = rect.bottom - rect.top;
        
        if (width <= 0 || height <= 0) {
            return null;
        }

        if (cachedImage == null || lastWidth != width || lastHeight != height) {
            cachedImage = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
            cachedPixels = ((DataBufferInt) cachedImage.getRaster().getDataBuffer()).getData();
            lastWidth = width;
            lastHeight = height;
        }

        HDC hdcScreen = User32.INSTANCE.GetDC(null);
        HDC hdcMemDC = GDI32.INSTANCE.CreateCompatibleDC(hdcScreen);
        HBITMAP hBitmap = GDI32.INSTANCE.CreateCompatibleBitmap(hdcScreen, width, height);
        HANDLE oldBitmap = GDI32.INSTANCE.SelectObject(hdcMemDC, hBitmap);

        GDI32.INSTANCE.BitBlt(hdcMemDC, 0, 0, width, height, hdcScreen, rect.left, rect.top, GDI32.SRCCOPY);

        BITMAPINFO bmi = new BITMAPINFO();
        bmi.bmiHeader.biWidth = width;
        bmi.bmiHeader.biHeight = -height;
        bmi.bmiHeader.biPlanes = 1;
        bmi.bmiHeader.biBitCount = 32;
        bmi.bmiHeader.biCompression = WinGDI.BI_RGB;

        Memory buffer = new Memory((long) width * height * 4);
        GDI32.INSTANCE.GetDIBits(hdcScreen, hBitmap, 0, height, buffer, bmi, WinGDI.DIB_RGB_COLORS);

        buffer.read(0, cachedPixels, 0, cachedPixels.length);

        GDI32.INSTANCE.SelectObject(hdcMemDC, oldBitmap);
        GDI32.INSTANCE.DeleteObject(hBitmap);
        GDI32.INSTANCE.DeleteDC(hdcMemDC);
        User32.INSTANCE.ReleaseDC(null, hdcScreen);

        return cachedImage;
    }

    public BufferedImage captureWindowRobot(HWND hwnd) {
        RECT rect = new RECT();
        User32.INSTANCE.GetWindowRect(hwnd, rect);
        
        int width = rect.right - rect.left;
        int height = rect.bottom - rect.top;
        
        if (width <= 0 || height <= 0) {
            return null;
        }

        return robot.createScreenCapture(new Rectangle(rect.left, rect.top, width, height));
    }

    public Rectangle getWindowBounds(HWND hwnd) {
        RECT rect = new RECT();
        User32.INSTANCE.GetWindowRect(hwnd, rect);
        return new Rectangle(rect.left, rect.top, rect.right - rect.left, rect.bottom - rect.top);
    }
}
