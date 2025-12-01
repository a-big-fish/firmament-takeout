package com.sky.mapper;

import com.sky.annotation.AutoFill;
import com.sky.entity.Dish;
import com.sky.enumeration.OperationType;
import com.sky.vo.DishVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;
import java.util.Map;

@Mapper
public interface DishMapper {

    /**
     * 根据分类id查询菜品数量
     * @param categoryId
     * @return
     */
    @Select("select count(id) from dish where category_id = #{categoryId}")
    Integer countByCategoryId(Long categoryId);

    @AutoFill(OperationType.INSERT)
    int addDish(Dish dish);

    List<DishVO> selectPage(Dish dish);

    @Update("update dish set status = #{status} where id = #{id}")
    void switchDishStatus(Dish dish);

    void deleteDish(List<Long> ids);

    @Select("select * from dish where id =#{id}")
    Dish selectById(Long id);

    DishVO selectDishById(Dish dish);


    @AutoFill(OperationType.UPDATE)
    void updateDish(Dish dish);

    List<Dish> selectByCategoryId(Dish dish);

    Integer countByMap(Map map);
}
