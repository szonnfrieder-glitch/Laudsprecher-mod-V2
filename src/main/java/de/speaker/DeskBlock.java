package de.speaker;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/** DJ-Pult: zwei nebeneinander mit gleicher Blickrichtung werden zu einem grossen. */
public class DeskBlock extends Block {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final EnumProperty<ChestType> PART = BlockStateProperties.CHEST_TYPE;

    public DeskBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(PART, ChestType.SINGLE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PART);
    }

    public static Direction partnerDirection(BlockState state) {
        Direction facing = state.getValue(FACING);
        return state.getValue(PART) == ChestType.LEFT ? facing.getClockWise() : facing.getCounterClockWise();
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        BlockState state = defaultBlockState().setValue(FACING, facing);
        for (ChestType part : new ChestType[] {ChestType.LEFT, ChestType.RIGHT}) {
            Direction side = part == ChestType.LEFT ? facing.getClockWise() : facing.getCounterClockWise();
            BlockState other = context.getLevel().getBlockState(context.getClickedPos().relative(side));
            if (other.is(this) && other.getValue(FACING) == facing && other.getValue(PART) == ChestType.SINGLE) {
                return state.setValue(PART, part);
            }
        }
        return state;
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
            Direction direction, BlockPos neighborPos, BlockState neighbor, RandomSource random) {
        boolean matching = neighbor.is(this) && neighbor.getValue(FACING) == state.getValue(FACING);
        if (state.getValue(PART) == ChestType.SINGLE) {
            if (matching && neighbor.getValue(PART) != ChestType.SINGLE
                    && partnerDirection(neighbor) == direction.getOpposite()) {
                return state.setValue(PART, neighbor.getValue(PART).getOpposite());
            }
        } else if (direction == partnerDirection(state) && !matching) {
            return state.setValue(PART, ChestType.SINGLE);
        }
        return state;
    }
}
