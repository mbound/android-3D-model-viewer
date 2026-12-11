package org.the3deer.android.viewer.ui.dialogs
import org.junit.Assert.*
import org.junit.Test
class LayerNamesTest {
    @Test fun layerAncestorSurvivesDeepNesting() {
        assertEquals(1, LayerNames.layerIndex(listOf("world","LAYER_BATHROOM_FIXTURES","WC","Bowl")))
        assertEquals(1, LayerNames.layerIndex(listOf("world","LAYER_FLOORS")))
        assertEquals(0, LayerNames.layerIndex(listOf("LAYER_STEELWORK","beam")))
    }
    @Test fun onlyNamedLayerRootsAreRecognized() {
        assertEquals(-1, LayerNames.layerIndex(listOf("world","wall")))
        assertEquals(-1, LayerNames.layerIndex(listOf("world","LAYER_")))
        assertEquals(1, LayerNames.layerIndex(listOf("world","layer_doors","LAYER_NESTED")))
    }
    @Test fun labelsAreReadable() {
        assertEquals("External walls", LayerNames.display("LAYER_EXTERNAL_WALLS"))
        assertEquals("Roof / ceiling", LayerNames.display("LAYER_ROOF_CEILING"))
        assertEquals("Windows / reveals", LayerNames.display("LAYER_WINDOWS_REVEALS"))
    }
}
