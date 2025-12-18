package com.overlay;

import com.sun.jna.platform.win32.User32;
import com.sun.jna.platform.win32.WinDef.HWND;
import com.sun.jna.platform.win32.WinDef.LPARAM;
import com.sun.jna.platform.win32.WinDef.WPARAM;
import com.sun.jna.platform.win32.WinUser;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;

public class InputForwarder {

    private HWND targetHwnd;

    private static final int WM_KEYDOWN = 0x0100;
    private static final int WM_KEYUP = 0x0101;
    private static final int WM_LBUTTONDOWN = 0x0201;
    private static final int WM_LBUTTONUP = 0x0202;
    private static final int WM_RBUTTONDOWN = 0x0204;
    private static final int WM_RBUTTONUP = 0x0205;
    private static final int WM_MOUSEMOVE = 0x0200;

    public InputForwarder(HWND targetHwnd) {
        this.targetHwnd = targetHwnd;
    }

    public void forwardKeyPress(KeyEvent event) {
        int vk = getVirtualKeyCode(event);
        if (vk != 0) {
            User32.INSTANCE.PostMessage(targetHwnd, WM_KEYDOWN, new WPARAM(vk), new LPARAM(0));
        }
    }

    public void forwardKeyRelease(KeyEvent event) {
        int vk = getVirtualKeyCode(event);
        if (vk != 0) {
            User32.INSTANCE.PostMessage(targetHwnd, WM_KEYUP, new WPARAM(vk), new LPARAM(0));
        }
    }

    public void forwardMousePress(MouseEvent event) {
        int lParam = makeLParam((int) event.getX(), (int) event.getY());
        if (event.getButton() == MouseButton.PRIMARY) {
            User32.INSTANCE.PostMessage(targetHwnd, WM_LBUTTONDOWN, new WPARAM(0), new LPARAM(lParam));
        } else if (event.getButton() == MouseButton.SECONDARY) {
            User32.INSTANCE.PostMessage(targetHwnd, WM_RBUTTONDOWN, new WPARAM(0), new LPARAM(lParam));
        }
    }

    public void forwardMouseRelease(MouseEvent event) {
        int lParam = makeLParam((int) event.getX(), (int) event.getY());
        if (event.getButton() == MouseButton.PRIMARY) {
            User32.INSTANCE.PostMessage(targetHwnd, WM_LBUTTONUP, new WPARAM(0), new LPARAM(lParam));
        } else if (event.getButton() == MouseButton.SECONDARY) {
            User32.INSTANCE.PostMessage(targetHwnd, WM_RBUTTONUP, new WPARAM(0), new LPARAM(lParam));
        }
    }

    public void forwardMouseMove(MouseEvent event) {
        int lParam = makeLParam((int) event.getX(), (int) event.getY());
        User32.INSTANCE.PostMessage(targetHwnd, WM_MOUSEMOVE, new WPARAM(0), new LPARAM(lParam));
    }

    private int makeLParam(int x, int y) {
        return (y << 16) | (x & 0xFFFF);
    }

    private int getVirtualKeyCode(KeyEvent event) {
        switch (event.getCode()) {
            case A: return 0x41;
            case B: return 0x42;
            case C: return 0x43;
            case D: return 0x44;
            case E: return 0x45;
            case F: return 0x46;
            case G: return 0x47;
            case H: return 0x48;
            case I: return 0x49;
            case J: return 0x4A;
            case K: return 0x4B;
            case L: return 0x4C;
            case M: return 0x4D;
            case N: return 0x4E;
            case O: return 0x4F;
            case P: return 0x50;
            case Q: return 0x51;
            case R: return 0x52;
            case S: return 0x53;
            case T: return 0x54;
            case U: return 0x55;
            case V: return 0x56;
            case W: return 0x57;
            case X: return 0x58;
            case Y: return 0x59;
            case Z: return 0x5A;
            case DIGIT0: return 0x30;
            case DIGIT1: return 0x31;
            case DIGIT2: return 0x32;
            case DIGIT3: return 0x33;
            case DIGIT4: return 0x34;
            case DIGIT5: return 0x35;
            case DIGIT6: return 0x36;
            case DIGIT7: return 0x37;
            case DIGIT8: return 0x38;
            case DIGIT9: return 0x39;
            case SPACE: return 0x20;
            case ENTER: return 0x0D;
            case ESCAPE: return 0x1B;
            case SHIFT: return 0x10;
            case CONTROL: return 0x11;
            case ALT: return 0x12;
            case UP: return 0x26;
            case DOWN: return 0x28;
            case LEFT: return 0x25;
            case RIGHT: return 0x27;
            case F1: return 0x70;
            case F2: return 0x71;
            case F3: return 0x72;
            case F4: return 0x73;
            case F5: return 0x74;
            case F6: return 0x75;
            case F7: return 0x76;
            case F8: return 0x77;
            case F9: return 0x78;
            case F10: return 0x79;
            case F11: return 0x7A;
            case F12: return 0x7B;
            default: return 0;
        }
    }
}



