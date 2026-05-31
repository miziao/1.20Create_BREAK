package com.mizi.create_break.recipe.fluid;

import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public final class BreakTableFluidHandlers {
    private static final String SOPHISTICATED_BACKPACK_CAPABILITY =
            "net.p3pp3rf1y.sophisticatedbackpacks.api.CapabilityBackpackWrapper";
    private static final String SOPHISTICATED_STORAGE_WRAPPER =
            "net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper";
    private static final String MEKANISM_FLUID_HANDLER = "mekanism.api.fluid.IMekanismFluidHandler";
    private static final String MEKANISM_FLUID_TANK = "mekanism.api.fluid.IExtendedFluidTank";
    private static final String MEKANISM_ACTION = "mekanism.api.Action";
    private static final String MEKANISM_AUTOMATION_TYPE = "mekanism.api.AutomationType";

    private static boolean sophisticatedBackpacksChecked;
    private static Capability<?> sophisticatedBackpackWrapperCapability;
    private static Class<?> sophisticatedStorageWrapperClass;
    private static Method sophisticatedGetFluidHandlerMethod;
    private static boolean mekanismChecked;
    private static Class<?> mekanismFluidHandlerClass;
    private static Class<?> mekanismActionClass;
    private static Class<?> mekanismAutomationTypeClass;
    private static Method mekanismGetFluidTanksMethod;
    private static Method mekanismTankInsertMethod;
    private static Method mekanismTankExtractMethod;
    private static Object mekanismActionSimulate;
    private static Object mekanismActionExecute;
    private static Object mekanismAutomationManual;

    private BreakTableFluidHandlers() {
    }

    public static Optional<IFluidHandlerItem> getItemFluidHandler(ItemStack stack) {
        if (stack.isEmpty()) {
            return Optional.empty();
        }

        Optional<IFluidHandlerItem> fluidUtilHandler = FluidUtil.getFluidHandler(stack).resolve();
        if (fluidUtilHandler.isPresent()) {
            return withOptionalWrapper(fluidUtilHandler.get());
        }

        Optional<IFluidHandlerItem> directHandler = stack.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).resolve();
        if (directHandler.isPresent()) {
            return withOptionalWrapper(directHandler.get());
        }

        return getSophisticatedBackpackFluidHandler(stack);
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static Optional<IFluidHandlerItem> getSophisticatedBackpackFluidHandler(ItemStack stack) {
        Capability capability = getSophisticatedBackpackWrapperCapability();
        if (capability == null || sophisticatedStorageWrapperClass == null || sophisticatedGetFluidHandlerMethod == null) {
            return Optional.empty();
        }

        Optional<?> wrapper = stack.getCapability(capability).resolve();
        if (wrapper.isEmpty() || !sophisticatedStorageWrapperClass.isInstance(wrapper.get())) {
            return Optional.empty();
        }

        try {
            Object fluidHandlerOptional = sophisticatedGetFluidHandlerMethod.invoke(wrapper.get());
            if (!(fluidHandlerOptional instanceof Optional<?> optional)) {
                return Optional.empty();
            }

            Object fluidHandler = optional.orElse(null);
            if (fluidHandler instanceof IFluidHandlerItem itemFluidHandler) {
                return Optional.of(itemFluidHandler);
            }
        } catch (ReflectiveOperationException ignored) {
            return Optional.empty();
        }

        return Optional.empty();
    }

    private static Capability<?> getSophisticatedBackpackWrapperCapability() {
        if (sophisticatedBackpacksChecked) {
            return sophisticatedBackpackWrapperCapability;
        }

        sophisticatedBackpacksChecked = true;

        try {
            Class<?> capabilityClass = Class.forName(SOPHISTICATED_BACKPACK_CAPABILITY);
            Method getCapabilityInstance = capabilityClass.getMethod("getCapabilityInstance");
            Object capability = getCapabilityInstance.invoke(null);
            if (capability instanceof Capability<?> typedCapability) {
                sophisticatedBackpackWrapperCapability = typedCapability;
            }

            sophisticatedStorageWrapperClass = Class.forName(SOPHISTICATED_STORAGE_WRAPPER);
            sophisticatedGetFluidHandlerMethod = sophisticatedStorageWrapperClass.getMethod("getFluidHandler");
        } catch (ReflectiveOperationException ignored) {
            sophisticatedBackpackWrapperCapability = null;
            sophisticatedStorageWrapperClass = null;
            sophisticatedGetFluidHandlerMethod = null;
        }

        return sophisticatedBackpackWrapperCapability;
    }

    private static Optional<IFluidHandlerItem> wrapMekanismFluidHandler(IFluidHandlerItem fluidHandler) {
        if (!loadMekanismReflection() || !mekanismFluidHandlerClass.isInstance(fluidHandler)) {
            return Optional.empty();
        }

        return Optional.of(new MekanismManualFluidHandler(fluidHandler));
    }

    private static Optional<IFluidHandlerItem> withOptionalWrapper(IFluidHandlerItem fluidHandler) {
        return wrapMekanismFluidHandler(fluidHandler)
                .or(() -> Optional.of(fluidHandler));
    }

    @SuppressWarnings({ "rawtypes", "unchecked" })
    private static boolean loadMekanismReflection() {
        if (mekanismChecked) {
            return mekanismFluidHandlerClass != null;
        }

        mekanismChecked = true;

        try {
            mekanismFluidHandlerClass = Class.forName(MEKANISM_FLUID_HANDLER);
            Class<?> mekanismFluidTankClass = Class.forName(MEKANISM_FLUID_TANK);
            mekanismActionClass = Class.forName(MEKANISM_ACTION);
            mekanismAutomationTypeClass = Class.forName(MEKANISM_AUTOMATION_TYPE);
            mekanismGetFluidTanksMethod = mekanismFluidHandlerClass.getMethod("getFluidTanks", Direction.class);
            mekanismTankInsertMethod = mekanismFluidTankClass.getMethod(
                    "insert",
                    FluidStack.class,
                    mekanismActionClass,
                    mekanismAutomationTypeClass
            );
            mekanismTankExtractMethod = mekanismFluidTankClass.getMethod(
                    "extract",
                    int.class,
                    mekanismActionClass,
                    mekanismAutomationTypeClass
            );
            mekanismActionSimulate = Enum.valueOf((Class<Enum>) mekanismActionClass.asSubclass(Enum.class), "SIMULATE");
            mekanismActionExecute = Enum.valueOf((Class<Enum>) mekanismActionClass.asSubclass(Enum.class), "EXECUTE");
            mekanismAutomationManual = Enum.valueOf(
                    (Class<Enum>) mekanismAutomationTypeClass.asSubclass(Enum.class),
                    "MANUAL"
            );
        } catch (ReflectiveOperationException | IllegalArgumentException | LinkageError ignored) {
            mekanismFluidHandlerClass = null;
            mekanismActionClass = null;
            mekanismAutomationTypeClass = null;
            mekanismGetFluidTanksMethod = null;
            mekanismTankInsertMethod = null;
            mekanismTankExtractMethod = null;
            mekanismActionSimulate = null;
            mekanismActionExecute = null;
            mekanismAutomationManual = null;
        }

        return mekanismFluidHandlerClass != null;
    }

    private static class MekanismManualFluidHandler implements IFluidHandlerItem {
        private final IFluidHandlerItem delegate;

        private MekanismManualFluidHandler(IFluidHandlerItem delegate) {
            this.delegate = delegate;
        }

        @Override
        public ItemStack getContainer() {
            return this.delegate.getContainer();
        }

        @Override
        public int getTanks() {
            return this.delegate.getTanks();
        }

        @Override
        public FluidStack getFluidInTank(int tank) {
            return this.delegate.getFluidInTank(tank);
        }

        @Override
        public int getTankCapacity(int tank) {
            return this.delegate.getTankCapacity(tank);
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack stack) {
            return this.delegate.isFluidValid(tank, stack);
        }

        @Override
        public int fill(FluidStack resource, IFluidHandler.FluidAction action) {
            if (resource.isEmpty()) {
                return 0;
            }

            try {
                Object tanksObject = mekanismGetFluidTanksMethod.invoke(this.delegate, (Direction) null);
                if (!(tanksObject instanceof List<?> tanks)) {
                    return this.delegate.fill(resource, action);
                }

                FluidStack remaining = resource.copy();
                Object mekanismAction = action.execute() ? mekanismActionExecute : mekanismActionSimulate;

                for (Object tank : tanks) {
                    if (remaining.isEmpty()) {
                        break;
                    }

                    Object remainder = mekanismTankInsertMethod.invoke(
                            tank,
                            remaining.copy(),
                            mekanismAction,
                            mekanismAutomationManual
                    );
                    if (!(remainder instanceof FluidStack remainingStack)) {
                        return this.delegate.fill(resource, action);
                    }

                    remaining = remainingStack.copy();
                }

                return Math.max(0, resource.getAmount() - remaining.getAmount());
            } catch (ReflectiveOperationException | RuntimeException ignored) {
                return this.delegate.fill(resource, action);
            }
        }

        @Override
        public FluidStack drain(FluidStack resource, IFluidHandler.FluidAction action) {
            if (resource.isEmpty()) {
                return FluidStack.EMPTY;
            }

            try {
                Object tanksObject = mekanismGetFluidTanksMethod.invoke(this.delegate, (Direction) null);
                if (!(tanksObject instanceof List<?> tanks)) {
                    return this.delegate.drain(resource, action);
                }

                int remainingAmount = resource.getAmount();
                int drainedAmount = 0;
                Object mekanismAction = action.execute() ? mekanismActionExecute : mekanismActionSimulate;

                for (int tankIndex = 0; tankIndex < tanks.size(); tankIndex++) {
                    if (remainingAmount <= 0) {
                        break;
                    }

                    FluidStack available = this.delegate.getFluidInTank(tankIndex);
                    if (!canDrainFrom(available, resource)) {
                        continue;
                    }

                    int requestedAmount = Math.min(remainingAmount, available.getAmount());
                    Object extracted = mekanismTankExtractMethod.invoke(
                            tanks.get(tankIndex),
                            requestedAmount,
                            mekanismAction,
                            mekanismAutomationManual
                    );
                    if (!(extracted instanceof FluidStack extractedStack)) {
                        return this.delegate.drain(resource, action);
                    }

                    if (extractedStack.isEmpty()) {
                        continue;
                    }

                    if (!canDrainFrom(extractedStack, resource)) {
                        return this.delegate.drain(resource, action);
                    }

                    int extractedAmount = Math.min(extractedStack.getAmount(), remainingAmount);
                    drainedAmount += extractedAmount;
                    remainingAmount -= extractedAmount;
                }

                if (drainedAmount <= 0) {
                    return FluidStack.EMPTY;
                }

                FluidStack drained = resource.copy();
                drained.setAmount(drainedAmount);
                return drained;
            } catch (ReflectiveOperationException | RuntimeException ignored) {
                return this.delegate.drain(resource, action);
            }
        }

        @Override
        public FluidStack drain(int maxDrain, IFluidHandler.FluidAction action) {
            return this.delegate.drain(maxDrain, action);
        }

        private boolean canDrainFrom(FluidStack available, FluidStack requested) {
            return !available.isEmpty()
                    && available.isFluidEqual(requested)
                    && Objects.equals(available.getTag(), requested.getTag());
        }
    }
}
