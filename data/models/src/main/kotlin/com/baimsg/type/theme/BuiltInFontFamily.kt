package com.baimsg.type.theme

import android.os.Parcel
import android.os.Parcelable
import androidx.compose.ui.text.googlefonts.GoogleFont
import kotlinx.parcelize.Parceler
import kotlinx.parcelize.Parcelize

/**
 * Create by Baimsg on 2026/3/13
 *
 */
@Parcelize
public enum class BuiltInFontFamily(public val googleFont: GoogleFont?) : Parcelable {
    Poppins(null),
    Roboto(GoogleFont("Roboto")),
    Montserrat(GoogleFont("Montserrat")),
    Nunito(GoogleFont("Nunito")),
    Rubik(GoogleFont("Rubik")),
    System(null);

    public companion object : Parceler<BuiltInFontFamily> {
        public override fun BuiltInFontFamily.write(parcel: Parcel, flags: Int): Unit =
            parcel.writeString(name)

        public override fun create(parcel: Parcel): BuiltInFontFamily =
            BuiltInFontFamily.valueOf(parcel.readString()!!)
    }
}