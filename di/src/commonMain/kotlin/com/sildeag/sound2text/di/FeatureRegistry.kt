package com.sildeag.sound2text.di

import com.sildeag.sound2text.core.feature.FeatureProvider

interface FeatureRegistry {
    val features: List<FeatureProvider>
    val processors: List<FeatureProvider>
        get() = features

    fun findByRoute(route: String): FeatureProvider? {
        return features.find { it.route == route || it.id == route }
    }
}

class FeatureRegistryImpl(
    private val _features: List<FeatureProvider>
) : FeatureRegistry {
    override val features: List<FeatureProvider> = _features.sortedBy { it.order }
}
/*
package com.sildeag.wac2wav.di


interface FeatureRegistry {
    val processors: List<FileProcessorFeature>
    fun findByRoute(route: String): FileProcessorFeature? {
        return processors.find { it.route == route || it.id == route }
    }
}
class FeatureRegistryImpl(
    private val _processors: List<FileProcessorFeature>
) : FeatureRegistry {
    override val processors: List<FileProcessorFeature> get() = _processors
}
*/
/*
package com.sildeag.wac2wav.di

interface FeatureRegistry {
    val processors: List<FileProcessorFeature>
}

class FeatureRegistryImpl(
    private val _processors: List<FileProcessorFeature>
) : FeatureRegistry {
    override val processors: List<FileProcessorFeature> get() = _processors
}
 */