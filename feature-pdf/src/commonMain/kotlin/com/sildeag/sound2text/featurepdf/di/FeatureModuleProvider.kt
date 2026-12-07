package com.sildeag.sound2text.featurepdf.di

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.sildeag.sound2text.core.feature.FeatureProvider
import com.sildeag.sound2text.featurepdf.model.PdfFeatureActions
import com.sildeag.sound2text.featurepdf.ui.FeaturePdfScreen
import com.sildeag.sound2text.featurepdf.viewmodel.FormDiscoveryViewModel
import com.sildeag.sound2text.featurepdf.viewmodel.PdfFeatureViewModel
import org.koin.compose.koinInject
import org.koin.core.module.Module

class PdfFeatureProvider : FeatureProvider {
    override val id: String = "pdf"
    override val title: String = "PDF Processor"
    override val route: String = "pdf"
    override val order: Int = 20
    val icon = Icons.Default.PictureAsPdf

    override val koinModules: List<Module> = listOf(featurePdfModule)

    @Composable
    override fun content() {
        val pdfViewModel: PdfFeatureViewModel = koinInject()
        val formViewModel: FormDiscoveryViewModel = koinInject()

        val pdfState by pdfViewModel.state.collectAsState()
        val formsMap by formViewModel.forms.collectAsState()

        LaunchedEffect(Unit) {
            formViewModel.loadForms()
        }

        FeaturePdfScreen(
            formsMap = formsMap,
            pdfState = pdfState,
            onPdfSelected = { bytes ->
                pdfViewModel.dispatch(PdfFeatureActions.LoadUiPdf(bytes))
                pdfViewModel.dispatch(PdfFeatureActions.ExtractText(bytes))
            },
            onPageSelected = { pageIndex ->
                pdfViewModel.dispatch(PdfFeatureActions.RenderPage(pageIndex))
            }
        )
    }
}