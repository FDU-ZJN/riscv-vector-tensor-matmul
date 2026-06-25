log_wave -recursive *
open_vcd cpu_wave.vcd
log_vcd [get_objects -r *]
run all
close_vcd
quit
