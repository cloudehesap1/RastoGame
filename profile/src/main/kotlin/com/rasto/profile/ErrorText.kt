package com.rasto.profile

import com.rasto.core.model.UsernameError
import com.rasto.networking.NakamaException

internal fun UsernameError.text(): String = when (this) {
    UsernameError.TOO_SHORT -> "En az 3 karakter olmalı"
    UsernameError.TOO_LONG -> "En fazla 20 karakter olabilir"
    UsernameError.INVALID_CHARS -> "Sadece harf, rakam, _ ve . kullanılabilir"
    UsernameError.NOT_ALLOWED -> "Bu kullanıcı adı kullanılamaz"
    UsernameError.TAKEN -> "Bu kullanıcı adı alınmış"
}

internal fun Throwable.userMessage(): String = when (this) {
    is NakamaException -> when (kind) {
        NakamaException.Kind.NETWORK -> "Sunucuya ulaşılamadı. Bağlantını kontrol et."
        NakamaException.Kind.CONFLICT -> UsernameError.TAKEN.text()
        NakamaException.Kind.UNAUTHORIZED -> "Oturumun sona erdi, tekrar giriş yap."
        NakamaException.Kind.FORBIDDEN -> "Bu işlem için yetkin yok."
        else -> message
    }
    else -> message ?: "Beklenmeyen bir hata oluştu"
}
