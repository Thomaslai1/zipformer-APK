package com.rockchip.gpadc.demo;

import android.app.Activity;
import android.content.res.AssetManager;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import com.rockchip.gpadc.demo.zipformer.ZipformerWrapper;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

public class MainActivity extends Activity {
    private TextView resultText;
    private Button runTestButton;
    private ZipformerWrapper zipformerWrapper;

    private static final String ASSET_DIR = "zipformer";
    private static final String ENCODER = "encoder-epoch-99-avg-1.rknn";
    private static final String DECODER = "decoder-epoch-99-avg-1.rknn";
    private static final String JOINER = "joiner-epoch-99-avg-1.rknn";
    private static final String VOCAB = "vocab.txt";
    private static final String TEST_WAV = "test.wav";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        resultText = (TextView) findViewById(R.id.resultText);
        runTestButton = (Button) findViewById(R.id.runTestButton);
        zipformerWrapper = new ZipformerWrapper();

        runTestButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                runBuiltinTest();
            }
        });
    }

    private void runBuiltinTest() {
        runTestButton.setEnabled(false);
        resultText.setText("正在拷贝模型并初始化，请稍等...");

        new Thread(new Runnable() {
            @Override
            public void run() {
                final String result = runZipformerOnTestWav();

                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        resultText.setText(result);
                        runTestButton.setEnabled(true);
                    }
                });
            }
        }).start();
    }

    private String runZipformerOnTestWav() {
        try {
            File modelDir = new File(getFilesDir(), "zipformer");
            if (!modelDir.exists() && !modelDir.mkdirs()) {
                return "ERROR: create model dir failed: " + modelDir.getAbsolutePath();
            }

            File encoder = copyAssetIfNeeded(ENCODER, modelDir);
            File decoder = copyAssetIfNeeded(DECODER, modelDir);
            File joiner = copyAssetIfNeeded(JOINER, modelDir);
            File vocab = copyAssetIfNeeded(VOCAB, modelDir);
            File testWav = copyAssetIfNeeded(TEST_WAV, modelDir);

            int ret = zipformerWrapper.init(
                    encoder.getAbsolutePath(),
                    decoder.getAbsolutePath(),
                    joiner.getAbsolutePath(),
                    vocab.getAbsolutePath());

            if (ret != 0) {
                return "ERROR: init failed, ret=" + ret + ", " + zipformerWrapper.lastError();
            }

            String text = zipformerWrapper.recognizeFile(testWav.getAbsolutePath());
            return "Zipformer output:\n" + text;
        } catch (Exception e) {
            return "ERROR: " + e.getMessage();
        }
    }

    private File copyAssetIfNeeded(String assetName, File dstDir) throws Exception {
        File dst = new File(dstDir, assetName);
        if (dst.exists() && dst.length() > 0) {
            return dst;
        }

        AssetManager assetManager = getAssets();
        InputStream input = null;
        FileOutputStream output = null;

        try {
            input = assetManager.open(ASSET_DIR + "/" + assetName);
            output = new FileOutputStream(dst);

            byte[] buffer = new byte[1024 * 1024];
            int read;
            while ((read = input.read(buffer)) != -1) {
                output.write(buffer, 0, read);
            }

            output.flush();
            return dst;
        } finally {
            if (output != null) {
                output.close();
            }
            if (input != null) {
                input.close();
            }
        }
    }

    @Override
    protected void onDestroy() {
        if (zipformerWrapper != null) {
            zipformerWrapper.release();
        }
        super.onDestroy();
    }
}
