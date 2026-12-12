package com.universalsdk.platform;

public final class PlatformConfig {
    public final String supabaseUrl, supabaseKey, cloudinaryCloudName, cloudinaryUploadPreset, telegramBotToken, telegramChatId;
    public final boolean allowRemoteJs, requireHttps;
    private PlatformConfig(Builder b) { supabaseUrl=b.supabaseUrl; supabaseKey=b.supabaseKey; cloudinaryCloudName=b.cloudinaryCloudName; cloudinaryUploadPreset=b.cloudinaryUploadPreset; telegramBotToken=b.telegramBotToken; telegramChatId=b.telegramChatId; allowRemoteJs=b.allowRemoteJs; requireHttps=b.requireHttps; }
    public static final class Builder {
        private String supabaseUrl="", supabaseKey="", cloudinaryCloudName="", cloudinaryUploadPreset="", telegramBotToken="", telegramChatId=""; private boolean allowRemoteJs=false, requireHttps=true;
        public Builder supabase(String url, String key) { supabaseUrl=url; supabaseKey=key; return this; }
        public Builder cloudinary(String cloudName, String uploadPreset) { cloudinaryCloudName=cloudName; cloudinaryUploadPreset=uploadPreset; return this; }
        public Builder telegram(String botToken, String chatId) { telegramBotToken=botToken; telegramChatId=chatId; return this; }
        public Builder allowRemoteJs(boolean value) { allowRemoteJs=value; return this; }
        public Builder requireHttps(boolean value) { requireHttps=value; return this; }
        public PlatformConfig build() { return new PlatformConfig(this); }
    }
}
