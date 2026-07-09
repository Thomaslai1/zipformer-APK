#ifndef ZIPFORMER_RUNNER_H_
#define ZIPFORMER_RUNNER_H_

#include <string>

#include "zipformer.h"

class ZipformerRunner {
public:
    ZipformerRunner();
    ~ZipformerRunner();

    int Init(const char* encoder_path,
             const char* decoder_path,
             const char* joiner_path,
             const char* vocab_path);

    int RecognizeWav(const char* wav_path, std::string* result);

    void Release();

    const std::string& LastError() const;

private:
    void FreeVocab();
    void SetError(const std::string& error);

    rknn_zipformer_context_t ctx_;
    VocabEntry vocab_[VOCAB_NUM];

    bool encoder_inited_;
    bool decoder_inited_;
    bool joiner_inited_;
    bool vocab_loaded_;

    std::string last_error_;
};

#endif