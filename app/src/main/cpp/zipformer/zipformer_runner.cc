#include "zipformer_runner.h"

#include <cstdlib>
#include <cstring>
#include <sstream>
#include <vector>

#include "audio_utils.h"

ZipformerRunner::ZipformerRunner()
    : encoder_inited_(false),
      decoder_inited_(false),
      joiner_inited_(false),
      vocab_loaded_(false) {
    memset(&ctx_, 0, sizeof(ctx_));
    memset(vocab_, 0, sizeof(vocab_));
}

ZipformerRunner::~ZipformerRunner() {
    Release();
}

void ZipformerRunner::SetError(const std::string& error) {
    last_error_ = error;
}

const std::string& ZipformerRunner::LastError() const {
    return last_error_;
}

void ZipformerRunner::FreeVocab() {
    for (int i = 0; i < VOCAB_NUM; ++i) {
        if (vocab_[i].token) {
            free(vocab_[i].token);
            vocab_[i].token = NULL;
        }
    }
    vocab_loaded_ = false;
}

int ZipformerRunner::Init(const char* encoder_path,
                          const char* decoder_path,
                          const char* joiner_path,
                          const char* vocab_path) {
    Release();

    int ret = read_vocab(vocab_path, vocab_);
    if (ret != 0) {
        SetError("read_vocab failed");
        return ret;
    }
    vocab_loaded_ = true;

    ret = init_zipformer_model(encoder_path, &ctx_.encoder_context);
    if (ret != 0) {
        SetError("init encoder failed");
        Release();
        return ret;
    }
    build_input_output(&ctx_.encoder_context);
    encoder_inited_ = true;

    ret = init_zipformer_model(decoder_path, &ctx_.decoder_context);
    if (ret != 0) {
        SetError("init decoder failed");
        Release();
        return ret;
    }
    build_input_output(&ctx_.decoder_context);
    decoder_inited_ = true;

    ret = init_zipformer_model(joiner_path, &ctx_.joiner_context);
    if (ret != 0) {
        SetError("init joiner failed");
        Release();
        return ret;
    }
    build_input_output(&ctx_.joiner_context);
    joiner_inited_ = true;

    last_error_.clear();
    return 0;
}

int ZipformerRunner::RecognizeWav(const char* wav_path, std::string* result) {
    if (!encoder_inited_ || !decoder_inited_ || !joiner_inited_ || !vocab_loaded_) {
        SetError("ZipformerRunner is not initialized");
        return -1;
    }

    if (!result) {
        SetError("result is null");
        return -1;
    }

    result->clear();

    audio_buffer_t audio;
    memset(&audio, 0, sizeof(audio));

    int ret = read_audio(wav_path, &audio);
    if (ret != 0) {
        SetError("read_audio failed");
        return ret;
    }

    if (audio.num_channels == 2) {
        ret = convert_channels(&audio);
        if (ret != 0) {
            if (audio.data) {
                free(audio.data);
            }
            SetError("convert_channels failed");
            return ret;
        }
    }

    if (audio.sample_rate != SAMPLE_RATE) {
        ret = resample_audio(&audio, audio.sample_rate, SAMPLE_RATE);
        if (ret != 0) {
            if (audio.data) {
                free(audio.data);
            }
            SetError("resample_audio failed");
            return ret;
        }
    }

    std::vector<std::string> recognized_text;
    std::vector<float> timestamp;
    float audio_length = 0.0f;

    ret = inference_zipformer_model(&ctx_, audio, vocab_,
                                    recognized_text, timestamp, audio_length);

    if (audio.data) {
        free(audio.data);
    }

    if (ret != 0) {
        SetError("inference_zipformer_model failed");
        return ret;
    }

    std::ostringstream oss;
    for (size_t i = 0; i < recognized_text.size(); ++i) {
        oss << recognized_text[i];
    }

    *result = oss.str();
    last_error_.clear();
    return 0;
}

void ZipformerRunner::Release() {
    if (encoder_inited_) {
        release_zipformer_model(&ctx_.encoder_context);
        encoder_inited_ = false;
    }

    if (decoder_inited_) {
        release_zipformer_model(&ctx_.decoder_context);
        decoder_inited_ = false;
    }

    if (joiner_inited_) {
        release_zipformer_model(&ctx_.joiner_context);
        joiner_inited_ = false;
    }

    FreeVocab();
    memset(&ctx_, 0, sizeof(ctx_));
}