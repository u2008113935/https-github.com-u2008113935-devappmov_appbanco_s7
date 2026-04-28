package com.example.appbanco_s7.data.remote

object SupabaseConfig {
    // Reemplaza con los valores de TU proyecto en supabase.com
    // Settings → API
    const val BASE_URL = "https://fxbovcpcwihysjcbouib.supabase.co/"
    const val ANON_KEY = "sb_publishable_uLiFGcdseeSfxKnJfDWZJQ_3GqZHHlg"

    // Headers que Supabase requiere
    const val HEADER_API_KEY = "apikey"
    const val HEADER_AUTH    = "Authorization"
    const val HEADER_CONTENT = "Content-Type"
}