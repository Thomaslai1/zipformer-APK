package com.rockchip.gpadc.demo;

import android.app.Activity;
import android.content.Intent;
import android.content.res.AssetManager;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import com.rockchip.gpadc.demo.zipformer.ZipformerWrapper;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

public class MainActivity extends Activity {
    private static final int REQUEST_SELECT_AUDIO = 1001;

    private TextView resultText;
    private Button runTestButton;
    private Button selectAudioButton;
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
        selectAudioButton = (Button) findViewById(R.id.selectAudioButton);
        zipformerWrapper = new ZipformerWrapper();

        runTestButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                runBuiltinTest();
            }
        });

        selectAudioButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                selectAudioFile();
            }
        });
    }

    private void runBuiltinTest() {
        setButtonsEnabled(false);
        resultText.setText("正在拷贝模型并初始化，请稍等...");

        new Thread(new Runnable() {
            @Override
            public void run() {
                String workerResult;
                try {
                    File modelDir = getZipformerDir();
                    File testWav = copyAssetIfNeeded(TEST_WAV, modelDir);
                    workerResult = runZipformerOnWav(testWav);
                } catch (Exception e) {
                    workerResult = "ERROR: " + e.getMessage();
                }
                final String result = workerResult;

                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        resultText.setText(result);
                        setButtonsEnabled(true);
                    }
                });
            }
        }).start();
    }

    private void selectAudioFile() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("audio/*");
        intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{
                "audio/wav",
                "audio/x-wav",
                "audio/wave"
        });
        startActivityForResult(intent, REQUEST_SELECT_AUDIO);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode != REQUEST_SELECT_AUDIO || resultCode != RESULT_OK || data == null) {
            return;
        }

        Uri audioUri = data.getData();
        if (audioUri == null) {
            resultText.setText("ERROR: 未选择音频文件");
            return;
        }

        runSelectedAudio(audioUri);
    }

    private void runSelectedAudio(final Uri audioUri) {
        setButtonsEnabled(false);
        resultText.setText("正在读取选定音频并识别...");

        new Thread(new Runnable() {
            @Override
            public void run() {
                String workerResult;
                try {
                    File selectedWav = copyUriToCache(audioUri);
                    workerResult = runZipformerOnWav(selectedWav);
                } catch (Exception e) {
                    workerResult = "ERROR: " + e.getMessage();
                }
                final String result = workerResult;

                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        resultText.setText(result);
                        setButtonsEnabled(true);
                    }
                });
            }
        }).start();
    }

    private String runZipformerOnWav(File wavFile) {
        try {
            File modelDir = getZipformerDir();
            File encoder = copyAssetIfNeeded(ENCODER, modelDir);
            File decoder = copyAssetIfNeeded(DECODER, modelDir);
            File joiner = copyAssetIfNeeded(JOINER, modelDir);
            File vocab = copyAssetIfNeeded(VOCAB, modelDir);

            int ret = zipformerWrapper.init(
                    encoder.getAbsolutePath(),
                    decoder.getAbsolutePath(),
                    joiner.getAbsolutePath(),
                    vocab.getAbsolutePath());

            if (ret != 0) {
                return "ERROR: init failed, ret=" + ret + ", " + zipformerWrapper.lastError();
            }

            String text = zipformerWrapper.recognizeFile(wavFile.getAbsolutePath());
            return "Zipformer output:\n" + text;
        } catch (Exception e) {
            return "ERROR: " + e.getMessage();
        }
    }

    private File getZipformerDir() throws Exception {
        File modelDir = new File(getFilesDir(), "zipformer");
        if (!modelDir.exists() && !modelDir.mkdirs()) {
            throw new Exception("create model dir failed: " + modelDir.getAbsolutePath());
        }
        return modelDir;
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

    private File copyUriToCache(Uri uri) throws Exception {
        File dst = new File(getCacheDir(), "selected.wav");
        InputStream input = null;
        FileOutputStream output = null;

        try {
            input = getContentResolver().openInputStream(uri);
            if (input == null) {
                throw new Exception("open selected audio failed");
            }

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

    private void setButtonsEnabled(boolean enabled) {
        runTestButton.setEnabled(enabled);
        selectAudioButton.setEnabled(enabled);
    }

    @Override
    protected void onDestroy() {
        if (zipformerWrapper != null) {
            zipformerWrapper.release();
        }
        super.onDestroy();
    }
}
