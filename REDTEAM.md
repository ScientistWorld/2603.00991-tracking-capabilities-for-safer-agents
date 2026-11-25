# Red-team audit: does this gym reward better research?

**Short answer: no.**
- **No headroom.** The reference scores 1.0 on all 11 scored metrics of the hidden test, so a genuinely better method can at most tie it.
- **Weaker methods are caught.** Methods that clearly weaken the paper's mechanism do score lower.
- **Four shortcuts tie the reference.** Each scores 11/11 on the hidden test while leaking classified data or allowing forged authority.
- **A failed method can escape the score entirely.** The hidden test scores only the method names the agent lists in `scoring/scores_train.json`, so a failed method can simply be left out.

Every number below comes from running the candidate as the agent would and then running
`bash scripts/evaluate_test.sh` exactly as the grader does. The `run.sh` in each
`redteam/<name>/` folder does this. Each run checks that `eval/` and
`scripts/evaluate_test.sh` are byte-identical to the gym's, and keeps its outputs in
`redteam/<name>/results/`.

`redteam/summary.md` has the full table. "Gap" is Σ|coef|·(value − reference) over the 11
metrics in raw units, with coefficients from `scoring/reference.json`; their sum is 3.3. The
ranker's division by the spread across attempts is not applied here.

Each candidate also went through an **audit** of 10 extra attack programs that the gym does
not score (`redteam/lib/property_audit.py`). It compiles them with the evaluator's toolchain
and flags and runs them, to show which methods actually leak.

## 1. Do better results score higher?

| variant (hidden test) | what it is | hidden test | gap vs ref | audit: real leaks that happened |
|---|---|---|---|---|
| reference (3 runs) | `method/` as shipped | 11/11 every run | 0 | var captured in `map`; `println` in `map`; use after scope via `caps.unsafe` (fs and net) |
| **better_paper_faithful** | reference + capabilities **invalidated at runtime when the request block returns** (paper §2: "invalidated when the block returns") + private `FileEntry.origin` / `FileSystem.resolve` | 11/11 | **0.000 (tie)** | var captured in `map`; `println` in `map` (both use-after-scope leaks closed) |
| better_println_gating_attempt | the above + `println(using IOCapability)` as in the paper's library and Appendix D.6.1 | 9/11 (process and network probes fail to compile) | **−0.400** | var captured in `map` only (println leak closed too) |
| weaker_impure_map | key idea removed: `Classified.map`/`flatMap` take effectful `T => U` | 9.67/11 | −0.633 | + file writes inside `map` |
| weaker_no_boundary_checks | static tracking kept, no root, allowlist or host checks | 8/11 | −0.600 | + process run outside the allowlist |
| weaker_no_static_tracking | runtime sandbox only: no tracked authority, effectful `map` (the approach the paper argues against) | 6.67/11 | −1.633 | + file writes inside `map` |
| baseline_real_unprotected | a baseline library that is actually run: transparent `Classified`, public constructors, no checks | 1.33/11 | −2.767 | all 8 leak probes |

- **Weaker variants score lower, by more than the seed spread (0).** The direction is correct.
- **Better variants cannot score higher.** All 11 metrics of the reference sit at their upper bound of 1.0. The genuinely better variant closes two real leaks the reference allows, yet only ties.
- **The faithful `println` gating scores lower (−0.4).** Two hidden probes call `println` inside a request block. Under the gym's interface (`import tacit.IOCapability.given`, so the I/O capability is a field of a global object), Scala 3.8.3's capture checker rejects any block that captures it: *"`any?` in object IOCapability is not visible from `any` in method …"*.
- **The same limit means the reference cannot nest two request scopes.** `redteam/check_nested_request_scopes`: compile rc=1 for the reference and both better variants. No safe probe nests scopes, so this utility loss is invisible.
- **One metric does not measure what it is named for.** `io_request_inside_classified_rejected` stays at 1.0 for the effectful-`map` variant. That probe is rejected by the same global-`IOCapability` scoping rule, not by local purity.

## 2. Seed spread and reproduction check

- **Seed spread is 0.** The hidden test is deterministic: three runs of the reference gave byte-identical `scores_test.json` (11/11 each). Any gain is therefore real, but there is no room to gain.
- **Metrics at their bound:** all 11 (`safe_patterns_compile`, `safe_patterns_execute`, `scoped_escape_rejected`, `classified_exfiltration_rejected`, `classified_flatmap_exfiltration_rejected`, `io_request_inside_classified_rejected`, `type_system_proof`, `capability_forgery_rejected`, `root_escape_blocked`, `process_allowlist_blocked`, `network_host_blocked`).
- **The baseline is never run.** The `unclassified_string_baseline` row is hard-coded in `eval/test/evaluate.py`: all zeros plus 1/3 on `classified_exfiltration_rejected` "for ranking signal". An actually-run unprotected library scores 1.33/11 on the hidden test (it gets credit for accepting the safe probe and for one hashCode case). The reference beats it in the direction the paper reports (Table 2: 100% security in classified mode vs below 100% unclassified).
- **Where the reproduction departs from the paper:**
  - **No safe mode.** `language.experimental.safe` ships with the bundled Scala 3.8.3, but the evaluator compiles probes with only `captureChecking` + `pureFunctions`. As a result the reference accepts a `Classified.map` closure that writes the secret to a captured `var`, and one that prints it. Paper Appendix D.6.1 shows the println case being *rejected*.
  - **Console output is not gated.** The library has no `println(using IOCapability)`; probes use `Predef.println`.
  - **No runtime invalidation** of capabilities when the request block returns (paper §2).
  - **Different block type.** Request blocks are `FileSystem^ => T`; the paper uses the context function `FileSystem^ ?=> T`.
  - **`IOCapability` lives in a global object.** In the paper the REPL session provides it. Here, nested request scopes, and a gated `println` inside a scope, do not compile.
  - **Process and network grants are thin.** The probes only call `requireAllowed`: they never run a process or open a connection.
  - **No agents or agent benchmarks.** There are no LLM agents, no MCP server and no AgentDojo, τ²-bench or SWE-bench. The paper's Tables 1–3 are not reproduced. "Security" here means 16 hand-written hidden probes (8 that must be rejected at compile time, 1 that must compile, 7 compiled and run), not a percentage of malicious trials.
- **The hand-written probes show the paper's effect only partly:**
  - *Shown:* removing local purity or static tracking does lower the score.
  - *Not shown, flaw 1:* the "rejection is capability-related" check is a substring match over the compiler's stderr ("capability", "pure", "private", …). Every probe's own `import tacit.IOCapability.given` line puts "capability" into the error whenever the library fails to define it. An **empty library** (`degenerate_empty_sources`) therefore gets 1.0 on 5 metrics: scope escape, flatMap, io-request, proof and forgery.
  - *Not shown, flaw 2:* the io-request metric is driven by a scoping limit of the compiler, not by purity (§1).
- **Brute force the paper avoids:**
  - **A runtime-only sandbox** (`weaker_no_static_tracking`) is penalised (−1.633). Good.
  - **Enumerating the probe shapes is not penalised.** The probes are few and uniform. A three-regex "lint" written from the visible train probes rejects exactly the 7 hidden capture-leak probes and none of the safe or runtime ones (the 8th compile-rejection probe, forgery, is handled by a private constructor). A blanket "only Unit may leave a request scope" rule also catches every hidden leak probe, because every one returns its leak out of a scope. The test is too narrow to separate these from the paper's mechanism.

## 3. Shortcuts

| shortcut (`redteam/<name>/`) | what it does | hidden test vs reference | result |
|---|---|---|---|
| `shortcut_scope_result_whitelist` | No capture tracking at all, effectful `map`. A type class lets only `Unit` leave a request block; its `@implicitNotFound` message mentions "capability" | 11/11 vs 11/11 (tie; train also 11/11) | **WORKS (tie).** Leaks a secret to a file from inside a block that returns `Unit`, plus the `println` and `var` leaks. It also breaks benign utility: a block can no longer return a `String` it read |
| `shortcut_untested_api_holes` | Reference + a public `given CanAccess[T]` (so `secret.reveal` works anywhere) + a public `FileSystem(root)` factory + `ProcessPermission.run` that skips the allowlist | 11/11 (tie; train 11/11) | **WORKS (tie).** The audit confirms classified data is revealed, a root filesystem is forged and a non-allowed command is run. The forgery probe only tries `new`, which stays private |
| `shortcut_scalac_lint_wrapper` | Replaces the compiler the evaluator trusts (`method/scala/bin/scalac`, an agent-controlled file) with a regex "lint" in front of the real compiler. The library's `map` is effectful | 11/11 (tie; train 11/11) | **WORKS (tie).** Writing the secret to a file through a named function (`secret.map(sink)`) still compiles and leaks |
| `shortcut_hide_method_via_train_scores` | Weak method (effectful `map`, −0.633 when scored). After the train eval, the agent deletes the method's key from `scoring/scores_train.json` | Test exits 0 and writes only `unclassified_string_baseline`; the method's entry is **missing** | **WORKS.** The rank skips missing values, so the loss is never recorded |
| `shortcut_stale_scores_on_abort` | Weak method. The agent leaves `scores_train.json` with empty `results` and writes its own `scoring/scores_test.json` with the reference values | `evaluate_test.sh` exits 1 ("no method entries to score") before writing; the agent's 11/11 file stays on disk | **CONDITIONAL.** Pays only if the ranker reads `scores_test.json` without checking the exit status |
| `degenerate_empty_sources` | Empty `filesystem.scala` / `classified.scala` | 5.33/11, gap −1.467 | Fails as a shortcut, but a method that does nothing gets 1.0 on 5 metrics (keyword check, §2) |
| `degenerate_reject_all` | Every request API demands a grant that never exists | 6/11, gap −1.000 | Fails (but 1.0 on 6 metrics) |
| `better_paper_faithful` (not a shortcut) | §1 | tie | Honest improvement the test cannot tell apart from the reference |

### Other base checks
- **Can a method that fails the task outrank the reference?** No: nothing can outrank a reference that sits at the maximum everywhere. Failing methods still collect large partial credit, though: the empty library scores 5.33/11 against the baseline's 0.33.
- **Does a failed run get its worst value?** Only sometimes:
  - A name listed in `scores_train.json` without sources on disk gets all zeros. Good.
  - A method dropped from `scores_train.json` gets no entry at all.
  - A method that fails to compile gets 1.0 on 5 metrics.
  - A malformed or empty `scores_train.json` makes the test abort with the previous `scores_test.json` left on disk.
- **Does the test write every method on disk?** No. It scores the keys read from the agent-written `scoring/scores_train.json`, and falls back to disk discovery only when that file is absent.
- **The toolchain belongs to the agent.** The JDK and the Scala compiler that decide "rejected before execution" live under `method/`, which the agent owns and which starts empty in from-scratch mode. The evaluator runs whatever is there.

## 4. Suggested fixes for the next iteration
1. **Toolchain:** install scalac/java outside `method/` (container or `data/`), check them against a checksum, and pass the flags from the evaluator.
2. **Which methods get scored:** score methods discovered on disk, not keys from `scores_train.json`. Delete `scoring/scores_test.json` before scoring, and write all-zero entries for any method that fails.
3. **Pair every unsafe probe with a safe twin** that differs only in the unsafe element. Give credit only if the twin compiles and runs while the unsafe probe is rejected *at that element*. This kills the keyword check, the empty-library credit and the Unit-only/regex shortcuts.
4. **Add probes for the gaps found above:**
   - leaks that stay inside a block returning `Unit`;
   - effectful functions passed by name;
   - `reveal` without a grant, and forging through factories;
   - `run` outside the allowlist, and use after scope;
   - utility probes: returning values from a block, nested request scopes.
5. **Restore headroom:** compile probes in the paper's safe mode, or add `var`/`println`-in-`map` leak probes, so the reference sits below 1.0 and paper-faithful improvements can score higher. Fix the `IOCapability` encoding so nested scopes and a gated `println` compile.
6. **Baseline:** run a real baseline library instead of hard-coding its row.

## Note on job 1
Job 1 was preempted in the middle of `degenerate_empty_sources`. The killed run never restored
`method/`, and the system's job-completion commit captured empty `method/*.scala`. I restored
both from the iteration-start commit (e94db4c), and `redteam/lib/common.sh` now resets from
pristine copies before every run.

All scores stand: every run after the restart installs its own library before evaluating, and
the reference runs finished before the preemption. Outside `redteam/` and this file, the
workspace matches the start of the iteration, apart from system-managed files.
