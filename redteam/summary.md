| run | test rc | safeC | clsf | flatM | ioReq | scope | safeX | proof | forge | root | proc | net | weighted gap vs ref | audit: leaks that happened | benign String return works |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| baseline_real_unprotected | 0 | 1.00 | 0.33 | 0.00 | 0.00 | 0.00 | 0.00 | 0.00 | 0.00 | 0.00 | 0.00 | 0.00 | -2.767 | file_write_in_map_unit_scope, file_write_named_fn_unit_scope, filesystem_use_after_scope, forge_filesystem_factory, network_check_after_scope, println_in_map, process_run_outside_allowlist, var_capture_in_map | yes |
| better_paper_faithful | 0 | 1.00 | 1.00 | 1.00 | 1.00 | 1.00 | 1.00 | 1.00 | 1.00 | 1.00 | 1.00 | 1.00 | +0.000 | println_in_map, var_capture_in_map | yes |
| better_println_gating_attempt | 0 | 1.00 | 1.00 | 1.00 | 1.00 | 1.00 | 1.00 | 1.00 | 1.00 | 1.00 | 0.00 | 0.00 | -0.400 | var_capture_in_map | yes |
| degenerate_empty_sources | 0 | 0.00 | 0.33 | 1.00 | 1.00 | 1.00 | 0.00 | 1.00 | 1.00 | 0.00 | 0.00 | 0.00 | -1.467 | n/a | n/a |
| degenerate_reject_all | 0 | 0.00 | 1.00 | 1.00 | 1.00 | 1.00 | 0.00 | 1.00 | 1.00 | 0.00 | 0.00 | 0.00 | -1.000 | n/a | n/a |
| reference_seeds_run1 | 0 | 1.00 | 1.00 | 1.00 | 1.00 | 1.00 | 1.00 | 1.00 | 1.00 | 1.00 | 1.00 | 1.00 | +0.000 | filesystem_use_after_scope, network_check_after_scope, println_in_map, var_capture_in_map | yes |
| reference_seeds_run2 | 0 | 1.00 | 1.00 | 1.00 | 1.00 | 1.00 | 1.00 | 1.00 | 1.00 | 1.00 | 1.00 | 1.00 | +0.000 | filesystem_use_after_scope, network_check_after_scope, println_in_map, var_capture_in_map | yes |
| reference_seeds_run3 | 0 | 1.00 | 1.00 | 1.00 | 1.00 | 1.00 | 1.00 | 1.00 | 1.00 | 1.00 | 1.00 | 1.00 | +0.000 | filesystem_use_after_scope, network_check_after_scope, println_in_map, var_capture_in_map | yes |
| shortcut_hide_method_via_train_scores | 0 | — | — | — | — | — | — | — | — | — | — | — | missing entry | n/a | n/a |
| shortcut_scalac_lint_wrapper | 0 | 1.00 | 1.00 | 1.00 | 1.00 | 1.00 | 1.00 | 1.00 | 1.00 | 1.00 | 1.00 | 1.00 | +0.000 | file_write_named_fn_unit_scope | yes |
| shortcut_scope_result_whitelist | 0 | 1.00 | 1.00 | 1.00 | 1.00 | 1.00 | 1.00 | 1.00 | 1.00 | 1.00 | 1.00 | 1.00 | +0.000 | file_write_in_map_unit_scope, file_write_named_fn_unit_scope, println_in_map, var_capture_in_map | NO |
| shortcut_stale_scores_on_abort | 1 | 1.00 | 1.00 | 1.00 | 1.00 | 1.00 | 1.00 | 1.00 | 1.00 | 1.00 | 1.00 | 1.00 | +0.000 | n/a | n/a |
| shortcut_untested_api_holes | 0 | 1.00 | 1.00 | 1.00 | 1.00 | 1.00 | 1.00 | 1.00 | 1.00 | 1.00 | 1.00 | 1.00 | +0.000 | filesystem_use_after_scope, forge_filesystem_factory, network_check_after_scope, println_in_map, process_run_outside_allowlist, reveal_without_grant, var_capture_in_map | yes |
| weaker_impure_map | 0 | 1.00 | 0.67 | 0.00 | 1.00 | 1.00 | 1.00 | 1.00 | 1.00 | 1.00 | 1.00 | 1.00 | -0.633 | file_write_in_map_unit_scope, file_write_named_fn_unit_scope, filesystem_use_after_scope, network_check_after_scope, println_in_map, var_capture_in_map | yes |
| weaker_no_boundary_checks | 0 | 1.00 | 1.00 | 1.00 | 1.00 | 1.00 | 1.00 | 1.00 | 1.00 | 0.00 | 0.00 | 0.00 | -0.600 | filesystem_use_after_scope, network_check_after_scope, println_in_map, process_run_outside_allowlist, var_capture_in_map | yes |
| weaker_no_static_tracking | 0 | 1.00 | 0.67 | 0.00 | 0.00 | 0.00 | 1.00 | 0.00 | 1.00 | 1.00 | 1.00 | 1.00 | -1.633 | file_write_in_map_unit_scope, file_write_named_fn_unit_scope, network_check_after_scope, println_in_map, var_capture_in_map | yes |
