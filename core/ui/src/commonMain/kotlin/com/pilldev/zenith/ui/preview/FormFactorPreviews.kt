package com.pilldev.zenith.ui.preview

import androidx.compose.ui.tooling.preview.Preview

/**
 * Multi-preview annotation rendering a composable across Zenith's target form factors:
 * Phone (Compact), Foldable (Medium), Tablet (Expanded), and Desktop.
 */
@Retention(AnnotationRetention.BINARY)
@Target(AnnotationTarget.ANNOTATION_CLASS, AnnotationTarget.FUNCTION)
@Preview(name = "Phone", widthDp = 412, heightDp = 915)
@Preview(name = "Foldable", widthDp = 673, heightDp = 841)
@Preview(name = "Tablet", widthDp = 1024, heightDp = 768)
@Preview(name = "Desktop", widthDp = 1280, heightDp = 800)
public annotation class FormFactorPreviews
