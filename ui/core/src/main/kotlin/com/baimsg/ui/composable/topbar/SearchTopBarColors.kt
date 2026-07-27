package com.baimsg.ui.composable.topbar

import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.material3.TopAppBarState
import androidx.compose.runtime.Stable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.takeOrElse

/**
 * Create by Baimsg on 2025/3/4
 *
 */
@Stable
public class SearchTopBarColors(
    public val containerColor: Color,
    public val scrolledContainerColor: Color,
    public val navigationIconContentColor: Color,
    public val titleContentColor: Color,
    public val actionIconContentColor: Color,
    public val searchTextFieldContainerColor: Color,
    public val searchTextContentColor: Color,
) {

    /**
     * Represents the container color used for the top app bar.
     *
     * A [colorTransitionFraction] provides a percentage value that can be used to generate a color.
     * Usually, an app bar implementation will pass in a [colorTransitionFraction] read from the
     * [TopAppBarState.collapsedFraction] or the [TopAppBarState.overlappedFraction].
     *
     * @param colorTransitionFraction a `0.0` to `1.0` value that represents a color transition
     *   percentage
     */
    @Stable
    internal fun containerColor(colorTransitionFraction: Float): Color {
        return lerp(
            containerColor,
            scrolledContainerColor,
            FastOutLinearInEasing.transform(colorTransitionFraction)
        )
    }

    public fun copy(
        containerColor: Color = this.containerColor,
        scrolledContainerColor: Color = this.scrolledContainerColor,
        navigationIconContentColor: Color = this.navigationIconContentColor,
        titleContentColor: Color = this.titleContentColor,
        actionIconContentColor: Color = this.actionIconContentColor,
        searchTextFieldContainerColor: Color = this.searchTextFieldContainerColor,
        searchTextContentColor: Color = this.searchTextContentColor,
    ): SearchTopBarColors =
        SearchTopBarColors(
            containerColor.takeOrElse { this.containerColor },
            scrolledContainerColor.takeOrElse { this.scrolledContainerColor },
            navigationIconContentColor.takeOrElse { this.navigationIconContentColor },
            titleContentColor.takeOrElse { this.titleContentColor },
            actionIconContentColor.takeOrElse { this.actionIconContentColor },
            searchTextFieldContainerColor.takeOrElse { this.searchTextFieldContainerColor },
            searchTextContentColor.takeOrElse { this.searchTextContentColor },
        )

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null || other !is SearchTopBarColors) return false

        if (containerColor != other.containerColor) return false
        if (scrolledContainerColor != other.scrolledContainerColor) return false
        if (navigationIconContentColor != other.navigationIconContentColor) return false
        if (titleContentColor != other.titleContentColor) return false
        if (actionIconContentColor != other.actionIconContentColor) return false
        if (searchTextFieldContainerColor != other.searchTextFieldContainerColor) return false
        if (searchTextContentColor != other.searchTextContentColor) return false

        return true
    }

    override fun hashCode(): Int {
        var result = containerColor.hashCode()
        result = 31 * result + scrolledContainerColor.hashCode()
        result = 31 * result + navigationIconContentColor.hashCode()
        result = 31 * result + titleContentColor.hashCode()
        result = 31 * result + actionIconContentColor.hashCode()
        result = 31 * result + searchTextFieldContainerColor.hashCode()
        result = 31 * result + searchTextContentColor.hashCode()
        return result
    }

}