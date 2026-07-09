package com.rockchip.gpadc.demo.zipformer;

public class ZipformerWrapper {
    static {
        System.loadLibrary("rknn4j");
    }

    public int init(String encoderPath,
                    String decoderPath,
                    String joinerPath,
                    String vocabPath) {
        return nativeInit(encoderPath, decoderPath, joinerPath, vocabPath);
    }

    public String recognizeFile(String wavPath) {
        return nativeRecognizeFile(wavPath);
    }

    public String lastError() {
        return nativeLastError();
    }

    public void release() {
        nativeRelease();
    }

    private native int nativeInit(String encoderPath,
                                  String decoderPath,
                                  String joinerPath,
                                  String vocabPath);

    private native String nativeRecognizeFile(String wavPath);

    private native String nativeLastError();

    private native void nativeRelease();
}
