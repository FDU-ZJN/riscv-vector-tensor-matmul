#!/bin/bash

export LD_LIBRARY_PATH=${LD_LIBRARY_PATH}:/home/fate/vivado/Vivado/2023.2/data/../lib/lnx64.o:/home/fate/vivado/Vivado/2023.2/data/../lib/lnx64.o/Default

xsim.dir/cpu_wave_tb_sa/axsim $@

if [ $? -ne 0 ] ; then
  echo "FATAL ERROR: Simulation exited unexpectantly"
fi
