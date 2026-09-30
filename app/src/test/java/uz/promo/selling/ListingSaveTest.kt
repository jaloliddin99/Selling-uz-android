package uz.promo.selling

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import okhttp3.RequestBody.Companion.toRequestBody
import org.junit.Assert.*
import org.junit.Test
import uz.promo.selling.data.remote.models.ModelSuccess
import uz.promo.selling.domain.repository.NetworkRepository
import uz.promo.selling.domain.state.Resource
import uz.promo.selling.domain.useCase.postNewProduct.PostNewProductUseCase
import uz.promo.selling.domain.useCase.postNewProduct.UpdateProductUseCase
import java.io.IOException
import java.lang.reflect.Proxy

class ListingSaveTest {
    private fun repository(result: () -> ModelSuccess): NetworkRepository =
        Proxy.newProxyInstance(
            NetworkRepository::class.java.classLoader,
            arrayOf(NetworkRepository::class.java)
        ) { _, method, _ ->
            check(method.name == "newProduct" || method.name == "updateProduct")
            result()
        } as NetworkRepository

    private fun operations(repo: NetworkRepository): List<Flow<Resource<ModelSuccess>>> = listOf(
        PostNewProductUseCase(repo)(
            "token", "Title", "Description", 1L, 0.0, 0.0, "Address", "Details", 1,
            false, emptyList(), "[]".toRequestBody()
        ),
        UpdateProductUseCase(repo)(
            "token", 1L, "Title", "Description", 1L, 0.0, 0.0, "Address", "Details",
            emptyList(), emptyList(), false, "[]".toRequestBody()
        )
    )

    @Test fun rejectedCreateAndEditProduceAnErrorInsteadOfSuccess() = runBlocking {
        for (flow in operations(repository { ModelSuccess("Listing rejected", false) })) {
            val events = flow.toList()
            assertTrue(events.first() is Resource.Loading)
            assertTrue(events.last() is Resource.Error)
            assertEquals("Listing rejected", events.last().message)
            assertFalse(events.any { it is Resource.Success })
        }
    }

    @Test fun successfulCreateAndEditStillProduceSuccess() = runBlocking {
        for (flow in operations(repository { ModelSuccess("Saved", true) })) {
            val result = flow.toList().last()
            assertTrue(result is Resource.Success)
            assertEquals(true, result.data?.success)
        }
    }

    @Test fun emptyRejectionMessageGetsFallback() = runBlocking {
        for (flow in operations(repository { ModelSuccess("", false) })) {
            assertFalse(flow.toList().last().message.isNullOrBlank())
        }
    }

    @Test fun networkFailureProducesAnError() = runBlocking {
        for (flow in operations(repository { throw IOException("offline") })) {
            assertTrue(flow.toList().last() is Resource.Error)
        }
    }

    @Test fun cancellationIsNotConvertedIntoASaveError() = runBlocking {
        for (flow in operations(repository { throw CancellationException("cancelled") })) {
            try {
                flow.toList()
                fail("Cancellation should propagate")
            } catch (_: CancellationException) {
                // Expected when the screen/request is cancelled.
            }
        }
    }
}
