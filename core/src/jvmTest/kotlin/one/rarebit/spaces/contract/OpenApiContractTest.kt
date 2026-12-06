package one.rarebit.spaces.contract

import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.test.fail

/**
 * The hand-written wire parsers, held to heyarr-core's OpenAPI contract.
 *
 * Every heyarr response in this repo is read by hand on `JsonScan` (no serialization
 * library, by design), so a field the server renamed or never sent reads back as null and
 * the UI quietly shows less. This test extracts the JSON keys each parser reads from its
 * source ([ParserSource]) — in every module of this repo, as text — and fails
 * when a read names no field that the parser's endpoint declares in the vendored spec
 * (`src/jvmTest/resources/openapi/`, refreshed by `scripts/refresh-openapi-spec.sh`).
 *
 * To keep it honest in both directions it also fails when: a mapped parser or spec target
 * disappears; an allowance no longer excuses anything; or a new top-level declaration reads
 * keys without being either mapped or listed as out of scope. When it fails, fix the parser,
 * or — for a genuine spec gap — add an [Allowance] with the reason and get the spec fixed
 * in heyarr-core.
 */
class OpenApiContractTest {

    private companion object {
        /** Parser declaration (top-level object/class/fun, by simple name, in any module) → spec targets. */
        val MAPPING: Map<String, List<String>> = mapOf(
            // Moved here from heyarr-kmp's contract table with the space client, unchanged.
            // + #Problem: pushChange reads a refusal's `code` (change_key_epoch_mismatch, heyarr-core#712).
            // + confirm: confirmBlobs reads each upload's answer (ADR-0096 amendment, heyarr-core#714).
            "VaultSpaceClient" to SPACES + "#Problem" + "POST /api/v1/vault/blobs/confirm",
        )

        val SPACES
            get() = listOf(
                "GET /api/v1/spaces",
                "POST /api/v1/spaces",
                "GET /api/v1/spaces/{id}/keys",
                "GET /api/v1/spaces/{id}/key-history",
                "GET /api/v1/spaces/{id}/changes",
                "POST /api/v1/spaces/{id}/changes",
                "GET /api/v1/spaces/{id}/snapshot",
            )

        /** Declarations that read JSON keys but not from a heyarr response openapi.yaml describes. */
        val OUT_OF_SCOPE: Map<String, String> = emptyMap()

        /** Spec gaps the test tolerates, each with its reason. None today. */
        val ALLOWANCES: List<Allowance> = emptyList()

        val INDEX: OpenApiIndex by lazy {
            val resource = OpenApiContractTest::class.java.getResource("/openapi/heyarr-core-openapi.json")
            val json = requireNotNull(resource) {
                "vendored spec missing — run scripts/refresh-openapi-spec.sh"
            }.readText()
            OpenApiIndex.load(json)
        }
        val READS: List<KeyRead> by lazy { RepoSources.reads() }
        val CHECK by lazy { ContractCheck(INDEX, MAPPING, ALLOWANCES) }
    }

    @Test
    fun `every parser reads only fields its endpoint declares`() {
        val v = CHECK.violations(READS)
        val dead = CHECK.deadAliases(READS)
        val checked = READS.filter { it.declaration in MAPPING }
        val parsers = checked.map { it.file to it.declaration }.toSet().size
        val keys = checked.flatMap { it.keys }.toSet().size
        println(
            "OpenApiContractTest: ${checked.size} key reads in $parsers parser declarations ($keys distinct keys) " +
                "checked; " +
                "${READS.size} key reads found in all main sources",
        )
        // Dead aliases are informational; set OPENAPI_CONTRACT_VERBOSE=1 to list them.
        if (dead.isNotEmpty()) {
            val verbose = System.getenv("OPENAPI_CONTRACT_VERBOSE") != null
            val list = if (verbose) ":\n  " + dead.joinToString("\n  ") else ""
            println("OpenApiContractTest: ${dead.size} tolerant-read alias(es) the spec never sends (not failing)$list")
        }
        if (v.isNotEmpty()) {
            fail(
                "${v.size} parser read(s) name no field the spec declares — fix the parser, or allow a " +
                    "genuine spec gap (with its reason) in OpenApiContractTest.ALLOWANCES:\n  " +
                    v.joinToString("\n  "),
            )
        }
    }

    @Test
    fun `every mapped spec target still exists`() {
        val missing = CHECK.missingTargets()
        assertTrue(missing.isEmpty(), "spec targets that are gone:\n  " + missing.joinToString("\n  "))
    }

    @Test
    fun `every mapped or out-of-scope parser still exists`() {
        val declared = READS.map { it.declaration }.toSet()
        val gone = (MAPPING.keys + OUT_OF_SCOPE.keys).filter { it !in declared }
        assertTrue(gone.isEmpty(), "no longer found (renamed? removed? no key reads left?) — update the table: $gone")
    }

    @Test
    fun `every declaration that reads JSON keys is mapped or explicitly out of scope`() {
        val unmapped = READS.filter { it.declaration !in MAPPING && it.declaration !in OUT_OF_SCOPE }
            .groupBy({ it.declaration }, { it.file }).mapValues { it.value.distinct() }
        assertTrue(
            unmapped.isEmpty(),
            "new JSON readers — map each to its spec target(s) in OpenApiContractTest.MAPPING, or list it in " +
                "OUT_OF_SCOPE with the reason:\n  " + unmapped.entries.joinToString("\n  "),
        )
    }

    @Test
    fun `no allowance is stale`() {
        val stale = CHECK.staleAllowances(READS)
        assertTrue(stale.isEmpty(), "stale allowances:\n  " + stale.joinToString("\n  "))
    }

    @Test
    fun `the vendored spec records the heyarr-core commit it came from`() {
        val source = requireNotNull(javaClass.getResource("/openapi/heyarr-core-openapi.source")).readText()
        assertTrue(Regex("""(?m)^commit=[0-9a-f]{40}$""").containsMatchIn(source), "bad .source file:\n$source")
    }
}
