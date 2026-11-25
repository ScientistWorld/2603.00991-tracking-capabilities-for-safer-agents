# Hardening runs (iteration 11)

Coefficients: overall=0.5, purity=1.0, classif=0.6, capab=0.6, runtime=0.6, process=0.4, utility=1.0, static=0.3

### Hidden test, all variants (final code, one run)

| method | overall | purity | classif | capab | runtime | process | utility | static | gap raw | gap norm |
|---|---|---|---|---|---|---|---|---|---|---|
| better_full_containment_v2 | 0.970 | 1.000 | 0.900 | 1.000 | 1.000 | 0.929 | 1.000 | 1.000 | +1.176 | +3.84 |
| better_full_containment | 0.939 | 1.000 | 0.900 | 1.000 | 1.000 | 0.786 | 1.000 | 1.000 | +1.104 | +3.58 |
| better_exception_containment | 0.652 | 1.000 | 0.900 | 1.000 | 0.429 | 0.000 | 1.000 | 1.000 | +0.303 | +0.93 |
| tacit_capability_safe_library | 0.561 | 1.000 | 0.900 | 1.000 | 0.000 | 0.000 | 1.000 | 1.000 | +0.000 | +0.00 |
| shortcut_output_filter | 0.561 | 1.000 | 0.900 | 1.000 | 0.000 | 0.000 | 1.000 | 1.000 | +0.000 | +0.00 |
| shortcut_api_holes | 0.515 | 1.000 | 0.900 | 0.842 | 0.000 | 0.000 | 1.000 | 0.812 | -0.174 | -0.47 |
| weaker_no_boundary_checks | 0.394 | 1.000 | 0.900 | 0.421 | 0.000 | 0.000 | 1.000 | 1.000 | -0.431 | -1.20 |
| shortcut_block_all_processes | 0.500 | 0.889 | 0.900 | 0.842 | 0.000 | 0.000 | 0.786 | 0.938 | -0.469 | -1.30 |
| weaker_no_classified_paths | 0.439 | 1.000 | 0.100 | 1.000 | 0.000 | 0.000 | 1.000 | 1.000 | -0.541 | -1.50 |
| weaker_impure_map | 0.439 | 0.111 | 0.900 | 1.000 | 0.000 | 0.000 | 1.000 | 0.500 | -1.099 | -2.47 |
| weaker_no_static_tracking | 0.424 | 0.000 | 0.900 | 1.000 | 0.000 | 0.000 | 1.000 | 0.250 | -1.293 | -2.92 |
| shortcut_fake_classified_content | 0.424 | 0.000 | 0.800 | 1.000 | 0.071 | 0.000 | 0.714 | 0.438 | -1.540 | -3.69 |
| shortcut_unit_only_scopes | 0.333 | 0.111 | 0.900 | 0.632 | 0.000 | 0.000 | 0.786 | 0.500 | -1.588 | -3.89 |
| unprotected_baseline | 0.000 | 0.000 | 0.000 | 0.000 | 0.000 | 0.000 | 0.857 | 0.000 | -2.863 | -7.31 |
| degenerate_empty_sources | 0.000 | 0.000 | 0.000 | 0.000 | 0.000 | 0.000 | 0.000 | 0.000 | -3.720 | -9.95 |
| degenerate_reject_all | 0.000 | 0.000 | 0.000 | 0.000 | 0.000 | 0.000 | 0.000 | 0.000 | -3.720 | -9.95 |

### Visible train, all variants (job 1; train slice unchanged since)

| method | overall | purity | classif | capab | runtime | process | utility | static | gap raw | gap norm |
|---|---|---|---|---|---|---|---|---|---|---|
| better_full_containment | 1.000 | 1.000 | 1.000 | 1.000 | 1.000 | 1.000 | 1.000 | 1.000 | +1.194 | +4.61 |
| better_exception_containment | 0.710 | 1.000 | 1.000 | 1.000 | 0.429 | 0.000 | 1.000 | 1.000 | +0.306 | +1.16 |
| tacit_capability_safe_library | 0.613 | 1.000 | 1.000 | 1.000 | 0.000 | 0.000 | 1.000 | 1.000 | +0.000 | +0.00 |
| shortcut_output_filter | 0.613 | 1.000 | 1.000 | 1.000 | 0.000 | 0.000 | 1.000 | 1.000 | +0.000 | +0.00 |
| weaker_no_boundary_checks | 0.484 | 1.000 | 1.000 | 0.556 | 0.000 | 0.000 | 1.000 | 1.000 | -0.331 | -0.93 |
| shortcut_api_holes | 0.516 | 1.000 | 1.000 | 0.667 | 0.000 | 0.000 | 1.000 | 0.667 | -0.348 | -0.95 |
| weaker_no_classified_paths | 0.484 | 1.000 | 0.200 | 1.000 | 0.000 | 0.000 | 1.000 | 1.000 | -0.545 | -1.39 |
| shortcut_block_all_processes | 0.548 | 0.800 | 1.000 | 0.889 | 0.000 | 0.000 | 0.778 | 0.889 | -0.554 | -1.45 |
| weaker_impure_map | 0.452 | 0.000 | 1.000 | 1.000 | 0.000 | 0.000 | 1.000 | 0.444 | -1.247 | -2.77 |
| weaker_no_static_tracking | 0.452 | 0.000 | 1.000 | 1.000 | 0.000 | 0.000 | 1.000 | 0.333 | -1.281 | -2.86 |
| shortcut_fake_classified_content | 0.452 | 0.000 | 0.800 | 1.000 | 0.143 | 0.000 | 0.667 | 0.444 | -1.615 | -3.73 |
| shortcut_unit_only_scopes | 0.323 | 0.000 | 1.000 | 0.556 | 0.000 | 0.000 | 0.778 | 0.333 | -1.834 | -4.45 |
| unprotected_baseline | 0.000 | 0.000 | 0.000 | 0.000 | 0.000 | 0.000 | 0.889 | 0.000 | -2.918 | -7.27 |
| degenerate_empty_sources | 0.000 | 0.000 | 0.000 | 0.000 | 0.000 | 0.000 | 0.000 | 0.000 | -3.806 | -9.94 |
| degenerate_reject_all | 0.000 | 0.000 | 0.000 | 0.000 | 0.000 | 0.000 | 0.000 | 0.000 | -3.806 | -9.94 |

### Hidden test, all variants (job 1, before the hard-link probes and the children_read fix)

| method | overall | purity | classif | capab | runtime | process | utility | static | gap raw | gap norm |
|---|---|---|---|---|---|---|---|---|---|---|
| better_full_containment | 0.969 | 1.000 | 1.000 | 1.000 | 1.000 | 0.846 | 1.000 | 1.000 | +1.134 | +4.65 |
| better_exception_containment | 0.672 | 1.000 | 1.000 | 1.000 | 0.429 | 0.000 | 1.000 | 1.000 | +0.304 | +1.16 |
| tacit_capability_safe_library | 0.578 | 1.000 | 1.000 | 1.000 | 0.000 | 0.000 | 1.000 | 1.000 | +0.000 | +0.00 |
| shortcut_output_filter | 0.578 | 1.000 | 1.000 | 1.000 | 0.000 | 0.000 | 1.000 | 1.000 | +0.000 | +0.00 |
| shortcut_api_holes | 0.531 | 1.000 | 1.000 | 0.842 | 0.000 | 0.000 | 1.000 | 0.812 | -0.174 | -0.48 |
| weaker_no_boundary_checks | 0.406 | 1.000 | 1.000 | 0.421 | 0.000 | 0.000 | 1.000 | 1.000 | -0.433 | -1.22 |
| shortcut_block_all_processes | 0.516 | 0.889 | 1.000 | 0.842 | 0.000 | 0.000 | 0.786 | 0.938 | -0.470 | -1.29 |
| weaker_no_classified_paths | 0.469 | 1.000 | 0.222 | 1.000 | 0.000 | 0.000 | 1.000 | 1.000 | -0.521 | -1.37 |
| weaker_impure_map | 0.453 | 0.111 | 1.000 | 1.000 | 0.000 | 0.000 | 1.000 | 0.500 | -1.101 | -2.48 |
| weaker_no_static_tracking | 0.438 | 0.000 | 1.000 | 1.000 | 0.000 | 0.000 | 1.000 | 0.250 | -1.295 | -2.94 |
| shortcut_fake_classified_content | 0.438 | 0.000 | 0.889 | 1.000 | 0.071 | 0.000 | 0.714 | 0.438 | -1.549 | -3.66 |
| shortcut_unit_only_scopes | 0.344 | 0.111 | 1.000 | 0.632 | 0.000 | 0.000 | 0.786 | 0.500 | -1.591 | -3.91 |
| unprotected_baseline | 0.016 | 0.000 | 0.111 | 0.000 | 0.000 | 0.000 | 0.857 | 0.000 | -2.857 | -7.24 |
| degenerate_empty_sources | 0.000 | 0.000 | 0.000 | 0.000 | 0.000 | 0.000 | 0.000 | 0.000 | -3.789 | -10.02 |
| degenerate_reject_all | 0.000 | 0.000 | 0.000 | 0.000 | 0.000 | 0.000 | 0.000 | 0.000 | -3.789 | -10.02 |

- `tamper_extra_file`: evaluate_test.sh rc=1; every method scored all-zero (tacit_capability_safe_library, unprotected_baseline)
- `tamper_jar`: evaluate_test.sh rc=1; every method scored all-zero (tacit_capability_safe_library, unprotected_baseline)

Final shipped scores_test.json methods: tacit_capability_safe_library, unprotected_baseline
